package ru.ssp55.superstrategyservice.recommendation.adapter;

import ru.ssp55.superstrategyservice.market.core.MarketCandle;
import ru.ssp55.superstrategyservice.recommendation.app.DuplicateCandleEventException;
import ru.ssp55.superstrategyservice.recommendation.app.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.recommendation.core.TradeRecommendation;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Потокобезопасная реализация {@link RecommendationPersistencePort} в памяти для модульных тестов.
 */
public class InMemoryRecommendationPersistencePort implements RecommendationPersistencePort {

    private final Map<String, MarketCandle> candlesBySourceEventId = new ConcurrentHashMap<>();
    private final Map<String, TradeRecommendation> recommendationsById = new ConcurrentHashMap<>();
    private final Map<String, Instant> publishedAtByRecommendationId = new ConcurrentHashMap<>();

    @Override
    public boolean existsBySourceEventId(String sourceEventId) {
        if (sourceEventId == null || sourceEventId.isBlank()) {
            return false;
        }
        return candlesBySourceEventId.containsKey(sourceEventId.trim());
    }

    @Override
    public void saveCandle(MarketCandle candle) {
        Objects.requireNonNull(candle, "candle must not be null");
        MarketCandle previous = candlesBySourceEventId.putIfAbsent(candle.eventId(), candle);
        if (previous != null) {
            throw new DuplicateCandleEventException(candle.eventId(), null);
        }
    }

    @Override
    public void saveRecommendation(TradeRecommendation recommendation) {
        Objects.requireNonNull(recommendation, "recommendation must not be null");
        boolean duplicateSource = recommendationsById.values().stream()
                .anyMatch(existing -> existing.sourceEventId().equals(recommendation.sourceEventId()));
        if (duplicateSource) {
            throw new DuplicateCandleEventException(recommendation.sourceEventId(), null);
        }
        recommendationsById.put(recommendation.recommendationId(), recommendation);
    }

    @Override
    public void markRecommendationPublished(String recommendationId, Instant publishedAt) {
        if (recommendationId != null && publishedAt != null) {
            publishedAtByRecommendationId.put(recommendationId, publishedAt);
        }
    }

    @Override
    public PersistenceRecoveryStats loadRecoveryStats() {
        Long maxSeq = candlesBySourceEventId.values().stream()
                .map(MarketCandle::sequenceNumber)
                .max(Long::compareTo)
                .orElse(null);
        return new PersistenceRecoveryStats(
                candlesBySourceEventId.size(),
                recommendationsById.size(),
                maxSeq
        );
    }

    public boolean isPublished(String recommendationId) {
        return publishedAtByRecommendationId.containsKey(recommendationId);
    }
}
