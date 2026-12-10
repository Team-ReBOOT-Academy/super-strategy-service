package ru.ssp55.superstrategyservice.trading.domain.model;

import java.util.Locale;

/**
 * Фаза торговой сессии платформы (глава 7 документации платформы).
 */
public enum TradingSessionPhase {
    OUTSIDE_MAIN_SESSION,
    MAIN_SESSION_WARMUP,
    MAIN_SESSION,
    FLATTEN,
    UNKNOWN;

    public static TradingSessionPhase fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            return UNKNOWN;
        }
        try {
            return TradingSessionPhase.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return UNKNOWN;
        }
    }
}
