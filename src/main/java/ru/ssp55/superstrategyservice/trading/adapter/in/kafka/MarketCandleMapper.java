package ru.ssp55.superstrategyservice.trading.adapter.in.kafka;

import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.EventEnvelope;

import java.math.BigDecimal;

/**
 * Преобразует JSON-событие {@code market.candle.closed} в валидную доменную модель {@link MarketCandle}.
 */
public class MarketCandleMapper {

    public static final String EXPECTED_EVENT_TYPE = "market.candle.closed";

    public MarketCandle toDomain(EventEnvelope<CandleClosedPayloadDto> envelope) {
        if (envelope == null) {
            throw new IllegalArgumentException("envelope must not be null");
        }
        if (!EXPECTED_EVENT_TYPE.equals(envelope.eventType())) {
            throw new IllegalArgumentException("Unexpected eventType: " + envelope.eventType());
        }
        if (!EventEnvelope.SCHEMA_VERSION_1_0.equals(envelope.schemaVersion())) {
            throw new IllegalArgumentException("Unsupported schemaVersion: " + envelope.schemaVersion());
        }
        if (envelope.correlationId() == null || envelope.correlationId().isBlank()) {
            throw new IllegalArgumentException("correlationId must not be blank");
        }
        if (envelope.producer() == null || envelope.producer().isBlank()) {
            throw new IllegalArgumentException("producer must not be blank");
        }
        CandleClosedPayloadDto payload = envelope.payload();
        if (payload == null) {
            throw new IllegalArgumentException("payload must not be null");
        }
        InstrumentDto instrumentDto = payload.instrument();
        if (instrumentDto == null) {
            throw new IllegalArgumentException("instrument must not be null");
        }
        if (instrumentDto.lotSize() == null) {
            throw new IllegalArgumentException("instrument.lotSize must not be null");
        }
        if (payload.sequenceNumber() == null) {
            throw new IllegalArgumentException("sequenceNumber must not be null");
        }
        if (payload.volume() == null) {
            throw new IllegalArgumentException("volume must not be null");
        }

        Instrument instrument = new Instrument(
                instrumentDto.ticker(),
                instrumentDto.figi(),
                instrumentDto.currency(),
                instrumentDto.lotSize()
        );

        return new MarketCandle(
                envelope.eventId(),
                envelope.occurredAt(),
                envelope.correlationId(),
                envelope.schemaVersion(),
                payload.runId(),
                instrument,
                payload.timeframe(),
                payload.sequenceNumber(),
                payload.candleTime(),
                payload.tradingDate(),
                TradingSessionPhase.fromString(payload.sessionPhase()),
                parsePrice(payload.open(), "open"),
                parsePrice(payload.high(), "high"),
                parsePrice(payload.low(), "low"),
                parsePrice(payload.close(), "close"),
                payload.volume(),
                Boolean.TRUE.equals(payload.isWarmup())
        );
    }

    private static BigDecimal parsePrice(String raw, String fieldName) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid decimal price for " + fieldName, e);
        }
    }
}
