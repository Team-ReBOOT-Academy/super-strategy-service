package ru.ssp55.superstrategyservice.trading.adapter.out.kafka;

import java.util.Map;

/**
 * JSON payload события {@code strategy.recommendation.created} (глава 8 документации платформы).
 */
public record RecommendationCreatedPayloadDto(
        String recommendationId,
        String sourceEventId,
        String runId,
        String secretKey,
        String strategyId,
        String accountId,
        String groupId,
        String instrument,
        long sequenceNumber,
        String signal,
        double confidence,
        int suggestedQuantity,
        String dataQuality,
        String reason,
        long processingTimeMs,
        Map<String, Object> metadata
) {
}
