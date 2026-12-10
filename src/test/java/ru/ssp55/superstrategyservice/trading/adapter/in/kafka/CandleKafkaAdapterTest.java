package ru.ssp55.superstrategyservice.trading.adapter.in.kafka;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.support.Acknowledgment;
import ru.ssp55.superstrategyservice.trading.application.ReceiveMarketCandleService;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.EventEnvelope;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CandleKafkaAdapterTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();
    private static final JavaType ENVELOPE_TYPE = JSON_MAPPER.getTypeFactory()
            .constructParametricType(EventEnvelope.class, CandleClosedPayloadDto.class);

    @Test
    void parsesOfficialChapter7CandleJsonAndUpdatesCounters() {
        var counters = new RuntimeActivityCounters();
        var useCase = new ReceiveMarketCandleService(counters);
        var mapper = new MarketCandleMapper();
        var listener = new CandleKafkaListener(JSON_MAPPER, mapper, useCase);
        var ack = mock(Acknowledgment.class);

        String json = """
                {
                  "eventId": "candle-example-51",
                  "eventType": "market.candle.closed",
                  "schemaVersion": "1.0",
                  "occurredAt": "2026-10-14T08:00:00Z",
                  "correlationId": "run-example-SBER-000051",
                  "causationId": null,
                  "producer": "market-data-loader",
                  "payload": {
                    "runId": "run-example",
                    "groupId": "market",
                    "instrument": {"ticker": "SBER", "figi": "", "currency": "RUB", "lotSize": 10},
                    "timeframe": "1m",
                    "sequenceNumber": 51,
                    "candleTime": "2026-04-01T08:00:00Z",
                    "tradingDate": "2026-04-01",
                    "sessionPhase": "MAIN_SESSION",
                    "open": "281.10",
                    "high": "281.80",
                    "low": "280.90",
                    "close": "281.40",
                    "volume": 150000,
                    "isWarmup": false
                  }
                }
                """;

        EventEnvelope<CandleClosedPayloadDto> parsedEnvelope = JSON_MAPPER.readValue(json, ENVELOPE_TYPE);
        MarketCandle mapped = mapper.toDomain(parsedEnvelope);
        assertThat(mapped.instrument().ticker()).isEqualTo("SBER");
        assertThat(mapped.instrument().lotSize()).isEqualTo(10);
        assertThat(mapped.sequenceNumber()).isEqualTo(51L);
        assertThat(mapped.tradingDate()).isEqualTo(LocalDate.of(2026, 4, 1));
        assertThat(mapped.sessionPhase()).isEqualTo(TradingSessionPhase.MAIN_SESSION);
        assertThat(mapped.open()).isEqualByComparingTo(new BigDecimal("281.10"));
        assertThat(mapped.high()).isEqualByComparingTo(new BigDecimal("281.80"));
        assertThat(mapped.low()).isEqualByComparingTo(new BigDecimal("280.90"));
        assertThat(mapped.close()).isEqualByComparingTo(new BigDecimal("281.40"));
        assertThat(mapped.candleTime()).isEqualTo(Instant.parse("2026-04-01T08:00:00Z"));
        assertThat(mapped.warmup()).isFalse();

        listener.onMessage(new ConsumerRecord<>("market.candle.default", 0, 10L, "SBER", json), ack);

        assertThat(counters.snapshot().processedCandles()).isEqualTo(1L);
        assertThat(counters.snapshot().lastProcessedSequenceNumber()).isEqualTo(51L);
        verify(ack).acknowledge();
    }

    @Test
    void supportsOlderMessagesWithoutTradingDateAndSessionPhase() {
        var counters = new RuntimeActivityCounters();
        var listener = new CandleKafkaListener(
                JSON_MAPPER,
                new MarketCandleMapper(),
                new ReceiveMarketCandleService(counters)
        );
        var ack = mock(Acknowledgment.class);

        String legacyJson = """
                {
                  "eventId": "candle-legacy-1",
                  "eventType": "market.candle.closed",
                  "schemaVersion": "1.0",
                  "occurredAt": "2026-10-14T08:00:00Z",
                  "correlationId": "run-1-GAZP-1",
                  "causationId": null,
                  "producer": "market-data-loader",
                  "payload": {
                    "runId": "run-1",
                    "groupId": "market",
                    "instrument": {"ticker": "GAZP", "figi": "BBG004730RP0", "currency": "RUB", "lotSize": 10},
                    "timeframe": "1m",
                    "sequenceNumber": 1,
                    "candleTime": "2026-04-01T08:00:00Z",
                    "open": "135.50",
                    "high": "136.00",
                    "low": "135.20",
                    "close": "135.90",
                    "volume": 5000,
                    "isWarmup": true
                  }
                }
                """;

        listener.onMessage(new ConsumerRecord<>("market.candle.default", 0, 11L, "GAZP", legacyJson), ack);

        assertThat(counters.snapshot().processedCandles()).isEqualTo(1L);
        assertThat(counters.snapshot().lastProcessedSequenceNumber()).isEqualTo(1L);
        verify(ack).acknowledge();
    }

    @Test
    void skipsInvalidMessagesWithoutCrashingAndAcknowledgesOffset() {
        var counters = new RuntimeActivityCounters();
        var listener = new CandleKafkaListener(
                JSON_MAPPER,
                new MarketCandleMapper(),
                new ReceiveMarketCandleService(counters)
        );

        String wrongEventType = """
                {
                  "eventId": "evt-x",
                  "eventType": "other.event",
                  "schemaVersion": "1.0",
                  "occurredAt": "2026-10-14T08:00:00Z",
                  "correlationId": "c-1",
                  "causationId": null,
                  "producer": "loader",
                  "payload": {}
                }
                """;

        String badPrice = """
                {
                  "eventId": "evt-bad-price",
                  "eventType": "market.candle.closed",
                  "schemaVersion": "1.0",
                  "occurredAt": "2026-10-14T08:00:00Z",
                  "correlationId": "c-2",
                  "causationId": null,
                  "producer": "loader",
                  "payload": {
                    "runId": "run-1",
                    "instrument": {"ticker": "SBER", "figi": "", "currency": "RUB", "lotSize": 10},
                    "timeframe": "1m",
                    "sequenceNumber": 2,
                    "candleTime": "2026-04-01T08:00:00Z",
                    "open": "not-a-number",
                    "high": "281.80",
                    "low": "280.90",
                    "close": "281.40",
                    "volume": 10
                  }
                }
                """;

        var ack1 = mock(Acknowledgment.class);
        var ack2 = mock(Acknowledgment.class);
        var ack3 = mock(Acknowledgment.class);

        listener.onMessage(new ConsumerRecord<>("market.candle.default", 0, 1L, "k", "{bad-json"), ack1);
        listener.onMessage(new ConsumerRecord<>("market.candle.default", 0, 2L, "k", wrongEventType), ack2);
        listener.onMessage(new ConsumerRecord<>("market.candle.default", 0, 3L, "k", badPrice), ack3);

        assertThat(counters.snapshot().processedCandles()).isZero();
        assertThat(counters.snapshot().lastProcessedSequenceNumber()).isNull();
        verify(ack1).acknowledge();
        verify(ack2).acknowledge();
        verify(ack3).acknowledge();
    }
}
