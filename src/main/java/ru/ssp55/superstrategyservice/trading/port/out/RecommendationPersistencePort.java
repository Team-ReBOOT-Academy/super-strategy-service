package ru.ssp55.superstrategyservice.trading.port.out;

import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradeRecommendation;

import java.time.Instant;

/**
 * Порт долговременного хранения обработанных свечей и торговых рекомендаций.
 */
public interface RecommendationPersistencePort {

    boolean existsBySourceEventId(String sourceEventId);

    void saveCandle(MarketCandle candle);

    void saveRecommendation(TradeRecommendation recommendation);

    void markRecommendationPublished(String recommendationId, Instant publishedAt);

    PersistenceRecoveryStats loadRecoveryStats();

    record PersistenceRecoveryStats(
            long candlesCount,
            long recommendationsCount,
            Long lastSequenceNumber
    ) {
    }
}
