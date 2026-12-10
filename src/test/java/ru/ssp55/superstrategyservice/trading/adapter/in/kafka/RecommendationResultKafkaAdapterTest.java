package ru.ssp55.superstrategyservice.trading.adapter.in.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.trading.application.HandleExecutionResultService;
import ru.ssp55.superstrategyservice.trading.domain.model.PositionSnapshot;
import ru.ssp55.superstrategyservice.shared.port.out.TransactionRunner;
import ru.ssp55.superstrategyservice.support.InMemoryPositionStore;
import ru.ssp55.superstrategyservice.support.InMemoryProcessedExecutionResultStore;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

class RecommendationResultKafkaAdapterTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();

    private static ServiceIdentity identity() {
        return new ServiceIdentity(
                "plotskiy-ra",
                "Плоцкий Роман",
                "МПБ-401",
                "super-strategy-service",
                "Multi-Strategy Service",
                "super-strategy-service",
                "PAIR-KEY-01",
                "desc"
        );
    }

    @Test
    void updatesPositionOnExecutedResultAndIgnoresDuplicatesForeignAndStaleEvents() {
        var positionStore = new InMemoryPositionStore();
        var useCase = new HandleExecutionResultService(
                identity(),
                positionStore,
                new InMemoryProcessedExecutionResultStore(),
                TransactionRunner.direct()
        );
        var listener = new RecommendationResultKafkaListener(JSON_MAPPER, useCase);
        var ack = mock(Acknowledgment.class);

        String executedJson = """
                {
                  "eventId": "exec-evt-51",
                  "eventType": "strategy.recommendation.result",
                  "schemaVersion": "1.0",
                  "occurredAt": "2026-10-14T08:00:01Z",
                  "correlationId": "run-example-SBER-000051",
                  "causationId": "rec-evt-51",
                  "producer": "trading-platform",
                  "payload": {
                    "recommendationId": "recommendation-example-51",
                    "sourceEventId": "candle-example-51",
                    "runId": "run-example",
                    "strategyId": "super-strategy-service",
                    "accountId": "plotskiy-ra",
                    "portfolioId": "plotskiy-ra",
                    "groupId": "МПБ-401",
                    "instrument": "SBER",
                    "sequenceNumber": 51,
                    "recommendationStatus": "ACCEPTED",
                    "accountSignal": "BUY",
                    "accountExecution": {
                      "executionId": "exec-51",
                      "side": "BUY",
                      "quantity": 10,
                      "price": "281.40",
                      "commission": "2.814000",
                      "status": "EXECUTED",
                      "reason": "Executed"
                    },
                    "accountPortfolio": {
                      "cash": "97183.186000",
                      "positionQuantity": 10,
                      "averagePrice": "281.40"
                    }
                  }
                }
                """;

        listener.onMessage(new ConsumerRecord<>("strategy.recommendation.result", 0, 1L, "SBER", executedJson), ack);
        assertThat(positionStore.findByInstrument("SBER"))
                .contains(new PositionSnapshot("SBER", 10L, 51L));

        // Чужой аккаунт и отклонённая операция не меняют позицию
        String foreignOrRejected = executedJson
                .replace("\"eventId\": \"exec-evt-51\"", "\"eventId\": \"exec-evt-52\"")
                .replace("\"accountId\": \"plotskiy-ra\"", "\"accountId\": \"other-student\"")
                .replace("\"positionQuantity\": 10", "\"positionQuantity\": 99");
        listener.onMessage(new ConsumerRecord<>("strategy.recommendation.result", 0, 2L, "SBER", foreignOrRejected), ack);

        String rejectedStatus = executedJson
                .replace("\"eventId\": \"exec-evt-51\"", "\"eventId\": \"exec-evt-53\"")
                .replace("\"status\": \"EXECUTED\"", "\"status\": \"REJECTED\"")
                .replace("\"positionQuantity\": 10", "\"positionQuantity\": 0");
        listener.onMessage(new ConsumerRecord<>("strategy.recommendation.result", 0, 3L, "SBER", rejectedStatus), ack);

        // Устаревший sequenceNumber игнорируется
        String staleSeq = executedJson
                .replace("\"eventId\": \"exec-evt-51\"", "\"eventId\": \"exec-evt-50\"")
                .replace("\"sequenceNumber\": 51", "\"sequenceNumber\": 50")
                .replace("\"positionQuantity\": 10", "\"positionQuantity\": 0");
        listener.onMessage(new ConsumerRecord<>("strategy.recommendation.result", 0, 4L, "SBER", staleSeq), ack);

        // Битый JSON не роняет слушатель
        listener.onMessage(new ConsumerRecord<>("strategy.recommendation.result", 0, 5L, "SBER", "{broken"), ack);

        assertThat(positionStore.findByInstrument("SBER"))
                .contains(new PositionSnapshot("SBER", 10L, 51L));
        verify(ack, times(5)).acknowledge();
    }
}
