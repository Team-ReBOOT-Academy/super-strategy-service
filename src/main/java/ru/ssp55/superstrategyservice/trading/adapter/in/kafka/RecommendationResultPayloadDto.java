package ru.ssp55.superstrategyservice.trading.adapter.in.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * JSON payload события {@code strategy.recommendation.result} (глава 9 документации платформы).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RecommendationResultPayloadDto(
        String recommendationId,
        String sourceEventId,
        String runId,
        String strategyId,
        String accountId,
        String groupId,
        String instrument,
        Long sequenceNumber,
        String recommendationStatus,
        String accountSignal,
        AccountExecutionDto accountExecution,
        AccountPortfolioDto accountPortfolio
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AccountExecutionDto(
            String executionId,
            String side,
            Long quantity,
            String status,
            String reason
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record AccountPortfolioDto(
            Long positionQuantity
    ) {
    }
}
