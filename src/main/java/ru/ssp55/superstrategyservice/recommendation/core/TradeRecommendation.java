package ru.ssp55.superstrategyservice.recommendation.core;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Доменная сущность исходящей рекомендации, полностью связанной с исходной свечой.
 */
public record TradeRecommendation(
        String eventId,
        String recommendationId,
        Instant occurredAt,
        String sourceEventId,
        String correlationId,
        String causationId,
        String runId,
        String instrument,
        long sequenceNumber,
        RecommendationSignal signal,
        double confidence,
        int suggestedQuantity,
        DataQuality dataQuality,
        String reason,
        long processingTimeMs,
        Map<String, Object> metadata
) {

    public TradeRecommendation {
        eventId = requireNonBlank(eventId, "eventId");
        recommendationId = requireNonBlank(recommendationId, "recommendationId");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        sourceEventId = requireNonBlank(sourceEventId, "sourceEventId");
        correlationId = requireNonBlank(correlationId, "correlationId");
        causationId = requireNonBlank(causationId, "causationId");
        runId = requireNonBlank(runId, "runId");
        instrument = requireNonBlank(instrument, "instrument");
        Objects.requireNonNull(signal, "signal must not be null");
        Objects.requireNonNull(dataQuality, "dataQuality must not be null");
        reason = requireNonBlank(reason, "reason");

        if (sequenceNumber < 0) {
            throw new IllegalArgumentException("sequenceNumber must be non-negative");
        }
        if (processingTimeMs < 0) {
            throw new IllegalArgumentException("processingTimeMs must be non-negative");
        }
        if (Double.isNaN(confidence) || Double.isInfinite(confidence) || confidence < 0.0 || confidence > 1.0) {
            throw new IllegalArgumentException("confidence must be within [0, 1]");
        }
        if (suggestedQuantity < 0) {
            throw new IllegalArgumentException("suggestedQuantity must be non-negative");
        }
        if (signal == RecommendationSignal.HOLD && suggestedQuantity != 0) {
            throw new IllegalArgumentException("suggestedQuantity must be 0 for HOLD signal");
        }
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }
}
