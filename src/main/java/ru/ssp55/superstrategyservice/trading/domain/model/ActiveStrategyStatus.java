package ru.ssp55.superstrategyservice.trading.domain.model;

import java.util.List;
import java.util.Objects;

/**
 * Текущее состояние выбора активной торговой стратегии.
 */
public record ActiveStrategyStatus(
        StrategyType activeStrategy,
        List<StrategyType> availableStrategies
) {
    public ActiveStrategyStatus {
        Objects.requireNonNull(activeStrategy, "activeStrategy must not be null");
        availableStrategies = availableStrategies == null ? List.of() : List.copyOf(availableStrategies);
    }
}
