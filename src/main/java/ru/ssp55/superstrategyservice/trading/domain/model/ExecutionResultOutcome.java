package ru.ssp55.superstrategyservice.trading.domain.model;

import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;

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

    public boolean belongsTo(ServiceIdentity identity) {
        Objects.requireNonNull(identity, "identity must not be null");
        return identity.accountId().equals(accountId) && identity.strategyId().equals(strategyId);
    }

    public boolean isExecuted() {
        return executionStatus == ExecutionResultStatus.EXECUTED;
    }
}
