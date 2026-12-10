package ru.ssp55.superstrategyservice.trading.domain.policy;

/**
 * Value Object параметров стратегии {@code EMA Crossover} с проверкой корректности.
 */
public record EmaStrategyParameters(
        int fastPeriod,
        int slowPeriod,
        int defaultLots,
        double confidenceScale
) {

    public EmaStrategyParameters {
        if (fastPeriod < 2) {
            throw new IllegalArgumentException("fastPeriod must be >= 2");
        }
        if (slowPeriod <= fastPeriod) {
            throw new IllegalArgumentException("slowPeriod must be greater than fastPeriod");
        }
        if (defaultLots < 1) {
            throw new IllegalArgumentException("defaultLots must be >= 1");
        }
        if (Double.isNaN(confidenceScale) || Double.isInfinite(confidenceScale) || confidenceScale <= 0.0) {
            throw new IllegalArgumentException("confidenceScale must be positive");
        }
    }

    public static EmaStrategyParameters defaults() {
        return new EmaStrategyParameters(9, 21, 1, 200.0);
    }

    public int windowSize() {
        return slowPeriod;
    }
}
