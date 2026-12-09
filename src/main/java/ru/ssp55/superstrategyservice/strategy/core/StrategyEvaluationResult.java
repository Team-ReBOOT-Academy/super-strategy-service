package ru.ssp55.superstrategyservice.strategy.core;

import ru.ssp55.superstrategyservice.recommendation.core.RecommendationDecision;

import java.util.Objects;

/**
 * Итог одного шага расчёта стратегии: обновлённое состояние потока и решение по свече.
 */
public record StrategyEvaluationResult(
        StreamIndicatorState nextState,
        RecommendationDecision decision
) {

    public StrategyEvaluationResult {
        Objects.requireNonNull(nextState, "nextState must not be null");
        Objects.requireNonNull(decision, "decision must not be null");
    }
}
