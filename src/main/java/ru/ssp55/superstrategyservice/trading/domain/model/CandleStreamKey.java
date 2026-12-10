package ru.ssp55.superstrategyservice.trading.domain.model;

/**
 * Ключ изоляции состояния стратегии и окна свечей по паре {@code runId + ticker}.
 */
public record CandleStreamKey(
        String runId,
        String ticker
) {

    public CandleStreamKey {
        if (runId == null || runId.isBlank()) {
            throw new IllegalArgumentException("runId must not be blank");
        }
        if (ticker == null || ticker.isBlank()) {
            throw new IllegalArgumentException("ticker must not be blank");
        }
        runId = runId.trim();
        ticker = ticker.trim();
    }
}
