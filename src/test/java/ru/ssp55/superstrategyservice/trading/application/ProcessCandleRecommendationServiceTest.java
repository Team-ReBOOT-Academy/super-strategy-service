package ru.ssp55.superstrategyservice.trading.application;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.support.InMemoryRecommendationPersistencePort;
import ru.ssp55.superstrategyservice.trading.domain.model.DataQuality;
import ru.ssp55.superstrategyservice.trading.domain.policy.HoldTradingStrategy;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;
import ru.ssp55.superstrategyservice.trading.domain.model.TradeRecommendation;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.port.out.TransactionRunner;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class ProcessCandleRecommendationServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-09T12:00:00Z"), ZoneOffset.UTC);

    private static ServiceIdentity identity() {
        return new ServiceIdentity(
                "plotskiy-ra",
                "Плоцкий Роман",
                "МПБ-401",
                "super-strategy-service",
                "Multi-Strategy Service",
                "super-strategy-service",
                "PAIR-KEY-01",
                "desc"
        );
    }

    private static MarketCandle sampleCandle() {
        return new MarketCandle(
                "candle-evt-51",
                Instant.parse("2026-10-14T08:00:00Z"),
                "run-example-SBER-000051",
                "1.0",
                "run-example",
                new Instrument("SBER", "", "RUB", 10),
                "1m",
                51L,
                Instant.parse("2026-04-01T08:00:00Z"),
                LocalDate.of(2026, 4, 1),
                TradingSessionPhase.MAIN_SESSION,
                new BigDecimal("281.10"),
                new BigDecimal("281.80"),
                new BigDecimal("280.90"),
                new BigDecimal("281.40"),
                150000L,
                false
        );
    }

    @Test
    void buildsLinkedHoldRecommendationAndUpdatesCounter() {
        List<TradeRecommendation> published = new ArrayList<>();
        var counters = new RuntimeActivityCounters();
        var useCase = new ProcessCandleRecommendationService(
                new HoldTradingStrategy(),
                identity(),
                () -> true,
                (rec, id) -> {
                    published.add(rec);
                    return CompletableFuture.completedFuture(null);
                },
                new InMemoryRecommendationPersistencePort(),
                TransactionRunner.direct(),
                counters,
                FIXED_CLOCK
        );

        useCase.onCandle(sampleCandle());

        assertThat(published).hasSize(1);
        TradeRecommendation rec = published.getFirst();
        assertThat(rec.eventId()).isNotBlank();
        assertThat(rec.recommendationId()).isNotBlank().isNotEqualTo(rec.eventId());
        assertThat(rec.occurredAt()).isEqualTo(FIXED_CLOCK.instant());
        assertThat(rec.sourceEventId()).isEqualTo("candle-evt-51");
        assertThat(rec.correlationId()).isEqualTo("run-example-SBER-000051");
        assertThat(rec.causationId()).isEqualTo("candle-evt-51");
        assertThat(rec.runId()).isEqualTo("run-example");
        assertThat(rec.instrument()).isEqualTo("SBER");
        assertThat(rec.sequenceNumber()).isEqualTo(51L);
        assertThat(rec.signal()).isEqualTo(RecommendationSignal.HOLD);
        assertThat(rec.confidence()).isZero();
        assertThat(rec.suggestedQuantity()).isZero();
        assertThat(rec.dataQuality()).isEqualTo(DataQuality.OK);
        assertThat(rec.reason()).isNotBlank();
        assertThat(rec.processingTimeMs()).isGreaterThanOrEqualTo(0L);
        assertThat(counters.snapshot().publishedRecommendations()).isEqualTo(1L);
    }

    @Test
    void skipsPublishingWhenServiceIsNotRegistered() {
        List<TradeRecommendation> published = new ArrayList<>();
        var counters = new RuntimeActivityCounters();
        var useCase = new ProcessCandleRecommendationService(
                new HoldTradingStrategy(),
                identity(),
                () -> false,
                (rec, id) -> {
                    published.add(rec);
                    return CompletableFuture.completedFuture(null);
                },
                new InMemoryRecommendationPersistencePort(),
                TransactionRunner.direct(),
                counters,
                FIXED_CLOCK
        );

        useCase.onCandle(sampleCandle());

        assertThat(published).isEmpty();
        assertThat(counters.snapshot().publishedRecommendations()).isZero();
    }

    @Test
    void doesNotIncrementCounterOrThrowWhenPublisherFails() {
        var counters = new RuntimeActivityCounters();
        var useCase = new ProcessCandleRecommendationService(
                new HoldTradingStrategy(),
                identity(),
                () -> true,
                (rec, id) -> {
                    throw new IllegalStateException("kafka unavailable");
                },
                new InMemoryRecommendationPersistencePort(),
                TransactionRunner.direct(),
                counters,
                FIXED_CLOCK
        );

        useCase.onCandle(sampleCandle());

        assertThat(counters.snapshot().publishedRecommendations()).isZero();
    }

    @Test
    void doesNotIncrementCounterWhenAsyncPublishFails() {
        var counters = new RuntimeActivityCounters();
        var useCase = new ProcessCandleRecommendationService(
                new HoldTradingStrategy(),
                identity(),
                () -> true,
                (rec, id) -> CompletableFuture.failedFuture(new IllegalStateException("broker timeout")),
                new InMemoryRecommendationPersistencePort(),
                TransactionRunner.direct(),
                counters,
                FIXED_CLOCK
        );

        useCase.onCandle(sampleCandle());

        assertThat(counters.snapshot().publishedRecommendations()).isZero();
    }

    @Test
    void savesCandleAndRecommendationBeforePublishingAndSkipsDuplicateSourceEventId() {
        var persistence = new InMemoryRecommendationPersistencePort();
        var counters = new RuntimeActivityCounters();
        var strategyEvaluations = new AtomicInteger();
        List<TradeRecommendation> published = new ArrayList<>();

        var useCase = new ProcessCandleRecommendationService(
                candle -> {
                    strategyEvaluations.incrementAndGet();
                    assertThat(persistence.existsBySourceEventId(candle.eventId())).isTrue();
                    return new HoldTradingStrategy().evaluate(candle);
                },
                identity(),
                () -> true,
                (rec, id) -> {
                    assertThat(persistence.existsBySourceEventId(rec.sourceEventId())).isTrue();
                    assertThat(persistence.loadRecoveryStats().recommendationsCount()).isEqualTo(1L);
                    assertThat(persistence.isPublished(rec.recommendationId())).isFalse();
                    published.add(rec);
                    return CompletableFuture.completedFuture(null);
                },
                persistence,
                TransactionRunner.direct(),
                counters,
                FIXED_CLOCK
        );

        useCase.onCandle(sampleCandle());
        useCase.onCandle(sampleCandle());

        assertThat(strategyEvaluations.get()).isEqualTo(1);
        assertThat(published).hasSize(1);
        assertThat(persistence.loadRecoveryStats().candlesCount()).isEqualTo(1L);
        assertThat(persistence.loadRecoveryStats().recommendationsCount()).isEqualTo(1L);
        assertThat(persistence.isPublished(published.getFirst().recommendationId())).isTrue();
        assertThat(counters.snapshot().publishedRecommendations()).isEqualTo(1L);
    }
}
