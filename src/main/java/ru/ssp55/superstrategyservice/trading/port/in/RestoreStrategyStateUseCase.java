package ru.ssp55.superstrategyservice.trading.port.in;

/**
 * Входящий порт восстановления состояния стратегии и позиций при запуске сервиса.
 */
public interface RestoreStrategyStateUseCase {

    StateRecoverySummary restore();

    record StateRecoverySummary(
            int restoredStreams,
            int restoredPositions,
            long persistedCandles,
            long persistedRecommendations,
            Long lastProcessedSequenceNumber
    ) {
    }
}
