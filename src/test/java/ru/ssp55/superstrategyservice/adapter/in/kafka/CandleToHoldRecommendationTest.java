package ru.ssp55.superstrategyservice.adapter.in.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ClassPathResource;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.Acknowledgment;
import ru.ssp55.superstrategyservice.adapter.in.kafka.CandleKafkaListener;
import ru.ssp55.superstrategyservice.adapter.in.kafka.MarketCandleMapper;
import ru.ssp55.superstrategyservice.application.trading.ReceiveMarketCandleService;
import ru.ssp55.superstrategyservice.application.trading.ProcessCandleRecommendationService;
import ru.ssp55.superstrategyservice.core.trading.HoldTradingStrategy;
import ru.ssp55.superstrategyservice.core.registration.ServiceIdentity;
import ru.ssp55.superstrategyservice.adapter.common.kafka.KafkaTopicProperties;
import ru.ssp55.superstrategyservice.adapter.out.kafka.KafkaRecommendationPublisher;
import ru.ssp55.superstrategyservice.core.shared.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.port.out.TransactionRunner;
import ru.ssp55.superstrategyservice.support.InMemoryRecommendationPersistencePort;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CandleToHoldRecommendationTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-09T12:00:00Z"), ZoneOffset.UTC);
    private static final KafkaTopicProperties TOPICS = new KafkaTopicProperties(
            "account.registration.request",
            "account.registration.result",
            "account.service.heartbeat",
            "market.candle.default",
            "strategy.recommendation.created",
            "strategy.recommendation.result"
    );

    private static ServiceIdentity identity() {
        return new ServiceIdentity(
                "plotskiy-ra",
                "Плоцкий Роман",
                "МПБ-401",
                "super-strategy-service",
                "Multi-Strategy Service",
                "super-strategy-service",
                "PAIR-KEY-01",
                "Сервис торговых стратегий"
        );
    }

    @Test
    void transformsSampleCandleJsonIntoContractCompliantHoldRecommendation() throws Exception {
        String sampleCandleJson = new ClassPathResource("fixtures/market-candle-closed-sample.json")
                .getContentAsString(StandardCharsets.UTF_8);

        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        ArgumentCaptor<String> jsonCaptor = ArgumentCaptor.forClass(String.class);
        when(kafkaTemplate.send(eq("strategy.recommendation.created"), eq("SBER"), jsonCaptor.capture()))
                .thenReturn(CompletableFuture.completedFuture(null));

        var counters = new RuntimeActivityCounters();
        var publisher = new KafkaRecommendationPublisher(kafkaTemplate, JSON_MAPPER, TOPICS);
        var recUseCase = new ProcessCandleRecommendationService(
                new HoldTradingStrategy(),
                identity(),
                () -> true,
                publisher,
                new InMemoryRecommendationPersistencePort(),
                TransactionRunner.direct(),
                counters,
                FIXED_CLOCK
        );
        var marketUseCase = new ReceiveMarketCandleService(counters, List.of(recUseCase));
        var listener = new CandleKafkaListener(JSON_MAPPER, new MarketCandleMapper(), marketUseCase);
        var ack = mock(Acknowledgment.class);

        listener.onMessage(
                new ConsumerRecord<>("market.candle.default", 0, 1L, "SBER", sampleCandleJson),
                ack
        );

        verify(ack).acknowledge();
        assertThat(counters.snapshot().processedCandles()).isEqualTo(1L);
        assertThat(counters.snapshot().publishedRecommendations()).isEqualTo(1L);
        assertThat(counters.snapshot().lastProcessedSequenceNumber()).isEqualTo(51L);

        JsonNode root = JSON_MAPPER.readTree(jsonCaptor.getValue());
        assertThat(root.get("eventId").asString()).isNotBlank();
        assertThat(root.get("eventType").asString()).isEqualTo("strategy.recommendation.created");
        assertThat(root.get("schemaVersion").asString()).isEqualTo("1.0");
        assertThat(root.get("occurredAt").asString()).isEqualTo("2026-12-09T12:00:00Z");
        assertThat(root.get("correlationId").asString()).isEqualTo("run-example-SBER-000051");
        assertThat(root.get("causationId").asString()).isEqualTo("candle-sample-51");
        assertThat(root.get("producer").asString()).isEqualTo("super-strategy-service");

        JsonNode payload = root.get("payload");
        assertThat(payload.get("recommendationId").asString()).isNotBlank();
        assertThat(payload.get("sourceEventId").asString()).isEqualTo("candle-sample-51");
        assertThat(payload.get("runId").asString()).isEqualTo("run-example");
        assertThat(payload.get("secretKey").asString()).isEqualTo("PAIR-KEY-01");
        assertThat(payload.get("strategyId").asString()).isEqualTo("super-strategy-service");
        assertThat(payload.get("accountId").asString()).isEqualTo("plotskiy-ra");
        assertThat(payload.get("groupId").asString()).isEqualTo("МПБ-401");
        assertThat(payload.get("instrument").asString()).isEqualTo("SBER");
        assertThat(payload.get("sequenceNumber").asLong()).isEqualTo(51L);
        assertThat(payload.get("signal").asString()).isEqualTo("HOLD");
        assertThat(payload.get("confidence").asDouble()).isZero();
        assertThat(payload.get("suggestedQuantity").asInt()).isZero();
        assertThat(payload.get("dataQuality").asString()).isEqualTo("OK");
        assertThat(payload.get("reason").asString()).isNotBlank();
        assertThat(payload.get("processingTimeMs").asLong()).isGreaterThanOrEqualTo(0L);
        assertThat(payload.get("metadata").isObject()).isTrue();
        assertThat(payload.get("metadata").size()).isZero();
    }

    @Test
    void rejectsCandleMissingCorrelationIdWithoutStoppingConsumerOrPublishing() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        var counters = new RuntimeActivityCounters();
        var publisher = new KafkaRecommendationPublisher(kafkaTemplate, JSON_MAPPER, TOPICS);
        var recUseCase = new ProcessCandleRecommendationService(
                new HoldTradingStrategy(),
                identity(),
                () -> true,
                publisher,
                new InMemoryRecommendationPersistencePort(),
                TransactionRunner.direct(),
                counters,
                FIXED_CLOCK
        );
        var marketUseCase = new ReceiveMarketCandleService(counters, List.of(recUseCase));
        var listener = new CandleKafkaListener(JSON_MAPPER, new MarketCandleMapper(), marketUseCase);
        var ack = mock(Acknowledgment.class);

        String missingCorrelationId = """
                {
                  "eventId": "candle-no-corr",
                  "eventType": "market.candle.closed",
                  "schemaVersion": "1.0",
                  "occurredAt": "2026-10-14T08:00:00Z",
                  "correlationId": "",
                  "causationId": null,
                  "producer": "market-data-loader",
                  "payload": {
                    "runId": "run-example",
                    "instrument": {"ticker": "SBER", "figi": "", "currency": "RUB", "lotSize": 10},
                    "timeframe": "1m",
                    "sequenceNumber": 52,
                    "candleTime": "2026-04-01T08:01:00Z",
                    "open": "281.10",
                    "high": "281.80",
                    "low": "280.90",
                    "close": "281.40",
                    "volume": 100
                  }
                }
                """;

        listener.onMessage(
                new ConsumerRecord<>("market.candle.default", 0, 2L, "SBER", missingCorrelationId),
                ack
        );

        verify(ack).acknowledge();
        verify(kafkaTemplate, never()).send(anyString(), anyString(), anyString());
        assertThat(counters.snapshot().processedCandles()).isZero();
        assertThat(counters.snapshot().publishedRecommendations()).isZero();
    }
}
