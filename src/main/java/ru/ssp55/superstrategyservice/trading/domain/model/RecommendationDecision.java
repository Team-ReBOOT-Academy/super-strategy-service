package ru.ssp55.superstrategyservice.trading.domain.model;

import java.util.Map;
import java.util.Objects;

/**
 * Решение торговой стратегии по одной закрытой свече с проверкой доменных инвариантов.
 */
public record RecommendationDecision(
        RecommendationSignal signal,
        double confidence,
        int suggestedQuantity,
        DataQuality dataQuality,
        String reason,
        Map<String, Object> metadata
) {

    public RecommendationDecision {
        Objects.requireNonNull(signal, "signal must not be null");
        Objects.requireNonNull(dataQuality, "dataQuality must not be null");
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("reason must not be blank");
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
        reason = reason.trim();
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
