package ru.ssp55.superstrategyservice.recommendation.app;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.market.app.MarketCandleHandler;
import ru.ssp55.superstrategyservice.market.core.MarketCandle;
import ru.ssp55.superstrategyservice.recommendation.core.RecommendationDecision;
import ru.ssp55.superstrategyservice.recommendation.core.TradeRecommendation;
import ru.ssp55.superstrategyservice.recommendation.core.TradingStrategy;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.core.RuntimeActivityCounters;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

/**
 * Сценарий преобразования закрытой свечи в торговую рекомендацию и её публикации.
 */
@Slf4j
public class ProcessCandleRecommendationUseCase implements MarketCandleHandler {

    private final TradingStrategy strategy;
    private final ServiceIdentity identity;
    private final PublishEligibilityPort eligibility;
    private final RecommendationEventPublisher publisher;
    private final RuntimeActivityCounters counters;
    private final Clock clock;

    public ProcessCandleRecommendationUseCase(
            TradingStrategy strategy,
            ServiceIdentity identity,
            PublishEligibilityPort eligibility,
            RecommendationEventPublisher publisher,
            RuntimeActivityCounters counters,
            Clock clock
    ) {
        this.strategy = Objects.requireNonNull(strategy, "strategy must not be null");
        this.identity = Objects.requireNonNull(identity, "identity must not be null");
        this.eligibility = Objects.requireNonNull(eligibility, "eligibility must not be null");
        this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
        this.counters = Objects.requireNonNull(counters, "counters must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public void onCandle(MarketCandle candle) {
        Objects.requireNonNull(candle, "candle must not be null");
        if (!eligibility.canPublishRecommendations()) {
            log.atWarn()
                    .addKeyValue("sourceEventId", candle.eventId())
                    .addKeyValue("runId", candle.runId())
                    .addKeyValue("ticker", candle.instrument().ticker())
                    .addKeyValue("sequenceNumber", candle.sequenceNumber())
                    .log("Skipped recommendation publishing because service is not registered");
            return;
        }

        long startedNanos = System.nanoTime();
        RecommendationDecision decision = strategy.evaluate(candle);
        long processingTimeMs = Math.max(0L, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos));

        var recommendation = new TradeRecommendation(
                UUID.randomUUID().toString(),
                UUID.randomUUID().toString(),
                clock.instant(),
                candle.eventId(),
                candle.correlationId(),
                candle.eventId(),
                candle.runId(),
                candle.instrument().ticker(),
                candle.sequenceNumber(),
                decision.signal(),
                decision.confidence(),
                decision.suggestedQuantity(),
                decision.dataQuality(),
                decision.reason(),
                processingTimeMs,
                decision.metadata()
        );

        try {
            CompletableFuture<Void> future = publisher.publish(recommendation, identity);
            if (future == null) {
                logPublishFailure(recommendation, new IllegalStateException("Publisher returned null future"));
                return;
            }
            future.whenComplete((ignored, ex) -> {
                if (ex != null) {
                    Throwable cause = ex instanceof CompletionException && ex.getCause() != null ? ex.getCause() : ex;
                    logPublishFailure(recommendation, cause);
                    return;
                }
                counters.recordRecommendationPublished();
                log.atInfo()
                        .addKeyValue("eventId", recommendation.eventId())
                        .addKeyValue("recommendationId", recommendation.recommendationId())
                        .addKeyValue("sourceEventId", recommendation.sourceEventId())
                        .addKeyValue("correlationId", recommendation.correlationId())
                        .addKeyValue("runId", recommendation.runId())
                        .addKeyValue("ticker", recommendation.instrument())
                        .addKeyValue("sequenceNumber", recommendation.sequenceNumber())
                        .addKeyValue("signal", recommendation.signal())
                        .addKeyValue("confidence", recommendation.confidence())
                        .addKeyValue("suggestedQuantity", recommendation.suggestedQuantity())
                        .addKeyValue("dataQuality", recommendation.dataQuality())
                        .addKeyValue("processingTimeMs", recommendation.processingTimeMs())
                        .log("Published trade recommendation");
            });
        } catch (Exception e) {
            logPublishFailure(recommendation, e);
        }
    }

    private void logPublishFailure(TradeRecommendation recommendation, Throwable error) {
        log.atWarn()
                .addKeyValue("eventId", recommendation.eventId())
                .addKeyValue("recommendationId", recommendation.recommendationId())
                .addKeyValue("sourceEventId", recommendation.sourceEventId())
                .addKeyValue("correlationId", recommendation.correlationId())
                .addKeyValue("runId", recommendation.runId())
                .addKeyValue("ticker", recommendation.instrument())
                .addKeyValue("sequenceNumber", recommendation.sequenceNumber())
                .addKeyValue("errorType", error.getClass().getSimpleName())
                .log("Failed to publish trade recommendation");
    }
}
