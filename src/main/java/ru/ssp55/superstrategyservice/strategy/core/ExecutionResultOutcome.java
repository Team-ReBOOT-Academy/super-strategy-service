package ru.ssp55.superstrategyservice.strategy.core;

import java.util.Objects;

/**
 * Доменное событие результата рекомендации из {@code strategy.recommendation.result}.
 */
public record ExecutionResultOutcome(
        String eventId,
        String accountId,
        String strategyId,
        String instrument,
        long sequenceNumber,
        ExecutionResultStatus executionStatus,
        long positionQuantity
) {

    public ExecutionResultOutcome {
        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("eventId must not be blank");
        }
        Objects.requireNonNull(executionStatus, "executionStatus must not be null");
    }
}
