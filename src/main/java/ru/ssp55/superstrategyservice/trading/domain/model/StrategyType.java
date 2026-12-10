package ru.ssp55.superstrategyservice.trading.domain.model;

import java.util.Arrays;
import java.util.Locale;

/**
 * Доступные типы торговых стратегий сервиса.
 */
public enum StrategyType {
    EMA_CROSSOVER,
    HOLD,
    ALTERNATING;

    public static StrategyType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException(
                    "Strategy type must not be blank. Available: " + Arrays.toString(values())
            );
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        try {
            return StrategyType.valueOf(normalized);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Unknown strategy type '" + raw.trim() + "'. Available: " + Arrays.toString(values())
            );
        }
    }
}
