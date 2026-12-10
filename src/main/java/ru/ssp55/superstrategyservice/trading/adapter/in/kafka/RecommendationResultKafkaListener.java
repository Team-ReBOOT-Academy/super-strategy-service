package ru.ssp55.superstrategyservice.trading.adapter.in.kafka;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.EventEnvelope;
import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultOutcome;
import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultStatus;
import ru.ssp55.superstrategyservice.trading.port.in.HandleExecutionResultUseCase;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.util.Locale;

/**
 * Kafka-слушатель результатов исполнения {@code strategy.recommendation.result}.
 */
@Slf4j
@Component
@ConditionalOnKafkaEnabled
public class RecommendationResultKafkaListener {

    private static final String EXPECTED_EVENT_TYPE = "strategy.recommendation.result";

    private final JsonMapper jsonMapper;
    private final JavaType envelopeType;
    private final HandleExecutionResultUseCase updatePositionUseCase;

    public RecommendationResultKafkaListener(
            JsonMapper jsonMapper,
            HandleExecutionResultUseCase updatePositionUseCase
    ) {
        this.jsonMapper = jsonMapper;
        this.envelopeType = jsonMapper.getTypeFactory()
                .constructParametricType(EventEnvelope.class, RecommendationResultPayloadDto.class);
        this.updatePositionUseCase = updatePositionUseCase;
    }

    @KafkaListener(
            id = "recommendation-result-listener",
            idIsGroup = false,
            groupId = "${app.kafka.group-id}",
            topics = "${app.kafka.topics.recommendation-result}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onMessage(ConsumerRecord<String, String> record, Acknowledgment acknowledgment) {
        try {
            EventEnvelope<RecommendationResultPayloadDto> envelope =
                    jsonMapper.readValue(record.value(), envelopeType);
            if (envelope == null
                    || !EXPECTED_EVENT_TYPE.equals(envelope.eventType())
                    || envelope.payload() == null) {
                log.warn("Skipped invalid recommendation result message");
                return;
            }
            RecommendationResultPayloadDto payload = envelope.payload();
            if (payload.accountExecution() == null
                    || payload.accountExecution().status() == null
                    || payload.accountPortfolio() == null
                    || payload.accountPortfolio().positionQuantity() == null
                    || payload.sequenceNumber() == null
                    || payload.instrument() == null) {
                return;
            }

            ExecutionResultStatus status = ExecutionResultStatus.valueOf(
                    payload.accountExecution().status().trim().toUpperCase(Locale.ROOT)
            );
            var outcome = new ExecutionResultOutcome(
                    envelope.eventId(),
                    payload.accountId(),
                    payload.strategyId(),
                    payload.instrument(),
                    payload.sequenceNumber(),
                    status,
                    payload.accountPortfolio().positionQuantity()
            );
            updatePositionUseCase.handle(outcome);
        } catch (Exception e) {
            log.atWarn()
                    .addKeyValue("topic", record.topic())
                    .addKeyValue("partition", record.partition())
                    .addKeyValue("offset", record.offset())
                    .addKeyValue("errorType", e.getClass().getSimpleName())
                    .log("Failed to process recommendation result message");
        } finally {
            acknowledgment.acknowledge();
        }
    }
}
