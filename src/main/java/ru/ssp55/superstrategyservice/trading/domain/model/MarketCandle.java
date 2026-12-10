package ru.ssp55.superstrategyservice.trading.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Доменная модель закрытой свечи с десятичными ценами ({@link BigDecimal}) и контекстом прогона.
 */
public record MarketCandle(
        String eventId,
        Instant occurredAt,
        String correlationId,
        String schemaVersion,
        String runId,
        Instrument instrument,
        String timeframe,
        long sequenceNumber,
        Instant candleTime,
        LocalDate tradingDate,
        TradingSessionPhase sessionPhase,
        BigDecimal open,
        BigDecimal high,
        BigDecimal low,
        BigDecimal close,
        long volume,
        boolean warmup
) {

    public MarketCandle {
        eventId = requireNonBlank(eventId, "eventId");
        schemaVersion = requireNonBlank(schemaVersion, "schemaVersion");
        runId = requireNonBlank(runId, "runId");
        timeframe = requireNonBlank(timeframe, "timeframe");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(instrument, "instrument must not be null");
        Objects.requireNonNull(candleTime, "candleTime must not be null");
        sessionPhase = sessionPhase == null ? TradingSessionPhase.UNKNOWN : sessionPhase;

        if (sequenceNumber < 0) {
            throw new IllegalArgumentException("sequenceNumber must be non-negative");
        }
        if (volume < 0) {
            throw new IllegalArgumentException("volume must be non-negative");
        }
        requirePositivePrice(open, "open");
        requirePositivePrice(high, "high");
        requirePositivePrice(low, "low");
        requirePositivePrice(close, "close");
        if (high.compareTo(low) < 0) {
            throw new IllegalArgumentException("high must not be less than low");
        }
    }

    public CandleStreamKey streamKey() {
        return new CandleStreamKey(runId, instrument.ticker());
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    private static void requirePositivePrice(BigDecimal price, String fieldName) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldName + " must be positive");
        }
    }
}
