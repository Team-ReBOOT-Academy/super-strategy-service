package ru.ssp55.superstrategyservice.trading.adapter.out.persistence;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.jdbc.core.JdbcTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.ssp55.superstrategyservice.trading.domain.model.CandleStreamKey;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataMarketCandleRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataPortfolioPositionRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataProcessedExecutionResultRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataStrategyStreamStateRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataTradeRecommendationRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.TradeRecommendationEntity;
import ru.ssp55.superstrategyservice.trading.application.ProcessCandleRecommendationService;
import ru.ssp55.superstrategyservice.trading.port.out.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;
import ru.ssp55.superstrategyservice.trading.domain.model.TradeRecommendation;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.port.out.TransactionRunner;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.trading.application.EmaCrossoverTradingStrategy;
import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;
import ru.ssp55.superstrategyservice.trading.port.out.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.trading.application.RestoreStrategyStateService;
import ru.ssp55.superstrategyservice.trading.port.in.RestoreStrategyStateUseCase;
import ru.ssp55.superstrategyservice.trading.port.out.StrategyStateStore;
import ru.ssp55.superstrategyservice.trading.application.HandleExecutionResultService;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaCrossoverEngine;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaStrategyParameters;
import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultOutcome;
import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultStatus;
import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(properties = "app.kafka.enabled=false")
@Testcontainers(disabledWithoutDocker = true)
class PostgresPersistenceRecoveryIntegrationTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-09T12:00:00Z"), ZoneOffset.UTC);
    private static final String RUN_ID = "run-recovery-1";
    private static final String TICKER = "SBER";

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private StrategyStateStore strategyStateStore;

    @Autowired
    private PositionStore positionStore;

    @Autowired
    private RecommendationPersistencePort persistencePort;

    @Autowired
    private TransactionRunner transactionRunner;

    @Autowired
    private ProcessedExecutionResultStore processedExecutionResultStore;

    @Autowired
    private SpringDataMarketCandleRepository candleRepository;

    @Autowired
    private SpringDataTradeRecommendationRepository recommendationRepository;

    @Autowired
    private SpringDataStrategyStreamStateRepository streamStateRepository;

    @Autowired
    private SpringDataPortfolioPositionRepository positionRepository;

    @Autowired
    private SpringDataProcessedExecutionResultRepository processedExecutionResultRepository;

    @BeforeEach
    void cleanTables() {
        recommendationRepository.deleteAll();
        candleRepository.deleteAll();
        streamStateRepository.deleteAll();
        positionRepository.deleteAll();
        processedExecutionResultRepository.deleteAll();
    }

    @Test
    void appliesFlywayMigrationsRecoversStateAcrossRestartDeduplicatesRedeliveryAndRollsBackAtomically() {
        Integer migrationCount = jdbcTemplate.queryForObject(
                "SELECT count(*) FROM flyway_schema_history WHERE version = '1' AND success = true",
                Integer.class
        );
        assertThat(migrationCount).isEqualTo(1);

        ServiceIdentity identity = identity();
        EmaStrategyParameters params = EmaStrategyParameters.defaults();
        List<TradeRecommendation> beforeRestartPublished = new ArrayList<>();
        var initialCounters = new RuntimeActivityCounters();

        var beforeRestartUseCase = new ProcessCandleRecommendationService(
                new EmaCrossoverTradingStrategy(new EmaCrossoverEngine(), strategyStateStore, positionStore, params),
                identity,
                () -> true,
                (rec, id) -> {
                    beforeRestartPublished.add(rec);
                    return CompletableFuture.completedFuture(null);
                },
                persistencePort,
                transactionRunner,
                initialCounters,
                FIXED_CLOCK
        );
        var beforeRestartPositionUseCase = new HandleExecutionResultService(
                identity,
                positionStore,
                processedExecutionResultStore,
                transactionRunner
        );

        // 21 нисходящая свеча прогрева + резкий разворот вверх на 22-й свече -> сигнал BUY
        for (int seq = 1; seq <= 21; seq++) {
            double close = 121.0 - seq; // 120.0 .. 100.0
            beforeRestartUseCase.onCandle(candle(seq, String.format("%.2f", close).replace(',', '.'), TradingSessionPhase.MAIN_SESSION));
        }
        MarketCandle candle22 = candle(22, "180.00", TradingSessionPhase.MAIN_SESSION);
        beforeRestartUseCase.onCandle(candle22);

        beforeRestartPositionUseCase.handle(new ExecutionResultOutcome(
                "exec-evt-22",
                identity.accountId(),
                identity.strategyId(),
                TICKER,
                22L,
                ExecutionResultStatus.EXECUTED,
                10L
        ));

        assertThat(beforeRestartPublished).hasSize(22);
        TradeRecommendation rec22 = beforeRestartPublished.getLast();
        assertThat(rec22.signal()).isEqualTo(RecommendationSignal.BUY);
        assertThat(rec22.sourceEventId()).isEqualTo(candle22.eventId());

        assertThat(candleRepository.count()).isEqualTo(22L);
        assertThat(recommendationRepository.count()).isEqualTo(22L);
        TradeRecommendationEntity savedRec22 = recommendationRepository.findBySourceEventId(candle22.eventId()).orElseThrow();
        assertThat(savedRec22.isPublishedToBroker()).isTrue();
        assertThat(savedRec22.getRecommendationId()).isEqualTo(rec22.recommendationId());

        // Имитируем полный перезапуск: чистые счётчики и новые объекты UseCase/Strategy поверх PostgreSQL
        var restartedCounters = new RuntimeActivityCounters();
        var restoreUseCase = new RestoreStrategyStateService(
                strategyStateStore,
                positionStore,
                persistencePort,
                restartedCounters
        );
        RestoreStrategyStateUseCase.StateRecoverySummary summary = restoreUseCase.restore();

        assertThat(summary.restoredStreams()).isEqualTo(1);
        assertThat(summary.restoredPositions()).isEqualTo(1);
        assertThat(summary.persistedCandles()).isEqualTo(22L);
        assertThat(summary.persistedRecommendations()).isEqualTo(22L);
        assertThat(summary.lastProcessedSequenceNumber()).isEqualTo(22L);
        assertThat(restartedCounters.snapshot().lastProcessedSequenceNumber()).isEqualTo(22L);

        List<TradeRecommendation> afterRestartPublished = new ArrayList<>();
        var afterRestartUseCase = new ProcessCandleRecommendationService(
                new EmaCrossoverTradingStrategy(new EmaCrossoverEngine(), strategyStateStore, positionStore, params),
                identity,
                () -> true,
                (rec, id) -> {
                    afterRestartPublished.add(rec);
                    return CompletableFuture.completedFuture(null);
                },
                persistencePort,
                transactionRunner,
                restartedCounters,
                FIXED_CLOCK
        );

        // Повторная доставка последней свечи #22 после перезапуска не создаёт вторую рекомендацию
        afterRestartUseCase.onCandle(candle22);
        assertThat(afterRestartPublished).isEmpty();
        assertThat(candleRepository.count()).isEqualTo(22L);
        assertThat(recommendationRepository.count()).isEqualTo(22L);

        // Продолжение активного прогона: #23 (HOLD без повторного прогрева) и #24 (FLATTEN -> CLOSE)
        afterRestartUseCase.onCandle(candle(23, "182.00", TradingSessionPhase.MAIN_SESSION));
        afterRestartUseCase.onCandle(candle(24, "183.00", TradingSessionPhase.FLATTEN));

        assertThat(afterRestartPublished).hasSize(2);
        TradeRecommendation rec23 = afterRestartPublished.get(0);
        assertThat(rec23.signal()).isEqualTo(RecommendationSignal.HOLD);
        assertThat(rec23.metadata()).containsKeys("fastEma", "slowEma");

        TradeRecommendation rec24 = afterRestartPublished.get(1);
        assertThat(rec24.signal()).isEqualTo(RecommendationSignal.SELL);
        assertThat(rec24.suggestedQuantity()).isEqualTo(1);
        assertThat(rec24.metadata())
                .containsEntry("positionEffect", "CLOSE")
                .containsEntry("targetPosition", 0)
                .containsEntry("currentPositionShares", 10L);

        assertThat(candleRepository.count()).isEqualTo(24L);
        assertThat(recommendationRepository.count()).isEqualTo(24L);

        // Проверка атомарности транзакции: сбой после мутации stateStore полностью откатывает и свечу, и state
        var failingUseCase = new ProcessCandleRecommendationService(
                c -> {
                    StreamIndicatorState existing = strategyStateStore.findByStreamKey(c.streamKey()).orElseThrow();
                    strategyStateStore.save(new StreamIndicatorState(
                            existing.streamKey(),
                            existing.tradingDate(),
                            999L,
                            existing.recentCloses(),
                            existing.fastEma(),
                            existing.slowEma(),
                            existing.prevFastEma(),
                            existing.prevSlowEma()
                    ));
                    throw new IllegalStateException("simulated mid-transaction crash");
                },
                identity,
                () -> true,
                (rec, id) -> CompletableFuture.completedFuture(null),
                persistencePort,
                transactionRunner,
                restartedCounters,
                FIXED_CLOCK
        );

        MarketCandle candle25 = candle(25, "184.00", TradingSessionPhase.MAIN_SESSION);
        assertThatThrownBy(() -> failingUseCase.onCandle(candle25))
                .isInstanceOf(IllegalStateException.class);

        assertThat(candleRepository.existsBySourceEventId(candle25.eventId())).isFalse();
        assertThat(candleRepository.count()).isEqualTo(24L);
        assertThat(recommendationRepository.count()).isEqualTo(24L);
        StreamIndicatorState persistedState = strategyStateStore.findByStreamKey(new CandleStreamKey(RUN_ID, TICKER))
                .orElseThrow();
        assertThat(persistedState.lastSequenceNumber()).isEqualTo(24L);
    }

    private static MarketCandle candle(long seq, String closePrice, TradingSessionPhase phase) {
        BigDecimal price = new BigDecimal(closePrice);
        return new MarketCandle(
                "evt-" + RUN_ID + "-" + TICKER + "-" + seq,
                Instant.parse("2026-12-09T10:00:00Z").plusSeconds(seq * 60),
                "corr-" + RUN_ID + "-" + TICKER + "-" + seq,
                "1.0",
                RUN_ID,
                new Instrument(TICKER, "BBG004730N88", "RUB", 10),
                "1m",
                seq,
                Instant.parse("2026-12-09T10:00:00Z").plusSeconds(seq * 60),
                LocalDate.of(2026, 12, 9),
                phase,
                price,
                price,
                price,
                price,
                1500L,
                false
        );
    }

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
}
