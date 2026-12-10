package ru.ssp55.superstrategyservice.trading.domain.model;

/**
 * Статус фактического исполнения торговой операции в портфеле платформы.
 */
public enum ExecutionResultStatus {
    EXECUTED,
    REJECTED,
    SKIPPED
}
