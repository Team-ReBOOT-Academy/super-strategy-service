package ru.ssp55.superstrategyservice.trading.adapter.out.persistence;

import org.springframework.dao.DataIntegrityViolationException;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.MarketCandleEntity;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.TradeRecommendationEntity;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataMarketCandleRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataTradeRecommendationRepository;
import ru.ssp55.superstrategyservice.trading.domain.exception.DuplicateCandleEventException;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradeRecommendation;
import ru.ssp55.superstrategyservice.trading.port.out.RecommendationPersistencePort;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.util.Objects;

/**
 * PostgreSQL/JPA-реализация {@link RecommendationPersistencePort}, обеспечивающая уникальность
 * {@code sourceEventId} и связь каждой сохранённой рекомендации с исходной свечой.
 */
public class JpaRecommendationPersistenceAdapter implements RecommendationPersistencePort {

    private final SpringDataMarketCandleRepository candleRepository;
    private final SpringDataTradeRecommendationRepository recommendationRepository;
    private final JsonMapper jsonMapper;
    private final Clock clock;

    public JpaRecommendationPersistenceAdapter(
            SpringDataMarketCandleRepository candleRepository,
            SpringDataTradeRecommendationRepository recommendationRepository,
            JsonMapper jsonMapper,
            Clock clock
    ) {
        this.candleRepository = Objects.requireNonNull(candleRepository, "candleRepository must not be null");
        this.recommendationRepository = Objects.requireNonNull(
                recommendationRepository,
                "recommendationRepository must not be null"
        );
        this.jsonMapper = Objects.requireNonNull(jsonMapper, "jsonMapper must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public boolean existsBySourceEventId(String sourceEventId) {
        if (sourceEventId == null || sourceEventId.isBlank()) {
            return false;
        }
        return candleRepository.existsBySourceEventId(sourceEventId.trim());
    }

    @Override
    public void saveCandle(MarketCandle candle) {
        Objects.requireNonNull(candle, "candle must not be null");
        var entity = new MarketCandleEntity(
                candle.eventId(),
                candle.correlationId(),
                candle.runId(),
                candle.instrument().ticker(),
                candle.instrument().figi(),
                candle.instrument().currency(),
                candle.instrument().lotSize(),
                candle.timeframe(),
                candle.sequenceNumber(),
                candle.candleTime(),
                candle.tradingDate(),
                candle.sessionPhase().name(),
                candle.open(),
                candle.high(),
                candle.low(),
                candle.close(),
                candle.volume(),
                candle.warmup(),
                candle.occurredAt(),
                clock.instant()
        );
        try {
            candleRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateCandleEventException(candle.eventId(), e);
        }
    }

    @Override
    public void saveRecommendation(TradeRecommendation recommendation) {
        Objects.requireNonNull(recommendation, "recommendation must not be null");
        String metadataJson = jsonMapper.writeValueAsString(recommendation.metadata());
        var entity = new TradeRecommendationEntity(
                recommendation.eventId(),
                recommendation.recommendationId(),
                recommendation.sourceEventId(),
                recommendation.correlationId(),
                recommendation.causationId(),
                recommendation.runId(),
                recommendation.instrument(),
                recommendation.sequenceNumber(),
                recommendation.signal().name(),
                recommendation.confidence(),
                recommendation.suggestedQuantity(),
                recommendation.dataQuality().name(),
                recommendation.reason(),
                recommendation.processingTimeMs(),
                metadataJson,
                false,
                recommendation.occurredAt(),
                null
        );
        try {
            recommendationRepository.saveAndFlush(entity);
        } catch (DataIntegrityViolationException e) {
            throw new DuplicateCandleEventException(recommendation.sourceEventId(), e);
        }
    }

    @Override
    public void markRecommendationPublished(String recommendationId, Instant publishedAt) {
        if (recommendationId == null || recommendationId.isBlank() || publishedAt == null) {
            return;
        }
        recommendationRepository.findByRecommendationId(recommendationId.trim()).ifPresent(entity -> {
            entity.markPublished(publishedAt);
            recommendationRepository.saveAndFlush(entity);
        });
    }

    @Override
    public PersistenceRecoveryStats loadRecoveryStats() {
        long candles = candleRepository.count();
        long recommendations = recommendationRepository.count();
        Long maxSequence = candleRepository.findMaxSequenceNumber().orElse(null);
        return new PersistenceRecoveryStats(candles, recommendations, maxSequence);
    }
}
