package ru.ssp55.superstrategyservice.trading.domain.policy;


import ru.ssp55.superstrategyservice.trading.domain.model.PositionSnapshot;
import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;
import ru.ssp55.superstrategyservice.support.InMemoryPositionStore;
import ru.ssp55.superstrategyservice.support.InMemoryStrategyStateStore;
import ru.ssp55.superstrategyservice.trading.application.EmaCrossoverTradingStrategy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class EmaSessionAndFlattenTest {

    private static MarketCandle candle(
            long seq,
            LocalDate tradingDate,
            TradingSessionPhase phase,
            String closePrice
    ) {
        return new MarketCandle(
                "evt-" + seq,
                Instant.parse("2026-04-04T08:00:00Z").plusSeconds(seq * 60),
                "corr-" + seq,
                "1.0",
                "run-1",
                new Instrument("SBER", "", "RUB", 10),
                "1m",
                seq,
                Instant.parse("2026-04-04T08:00:00Z").plusSeconds(seq * 60),
                tradingDate,
                phase,
                new BigDecimal(closePrice),
                new BigDecimal(closePrice),
                new BigDecimal(closePrice),
                new BigDecimal(closePrice),
                1000L,
                false
        );
    }

    @Test
    void doesNotOpenPositionsInOutsideMainSessionOrWarmupPhase() {
        var params = new EmaStrategyParameters(3, 5, 1, 200.0);
        var strategy = new EmaCrossoverTradingStrategy(
                new EmaCrossoverEngine(),
                new InMemoryStrategyStateStore(),
                new InMemoryPositionStore(),
                params
        );

        LocalDate date = LocalDate.of(2026, 4, 1);
        double[] prices = {100, 99, 98, 97, 96, 120};
        for (int i = 0; i < prices.length; i++) {
            TradingSessionPhase phase = i < 4
                    ? TradingSessionPhase.MAIN_SESSION_WARMUP
                    : TradingSessionPhase.OUTSIDE_MAIN_SESSION;
            RecommendationDecision decision = strategy.evaluate(
                    candle(i + 1L, date, phase, String.format("%.2f", prices[i]).replace(',', '.'))
            );
            assertThat(decision.signal()).isEqualTo(RecommendationSignal.HOLD);
            assertThat(decision.suggestedQuantity()).isZero();
        }
    }

    @Test
    void emitsExplicitCloseRecommendationInFlattenForOpenLongAndShortPositions() {
        var params = new EmaStrategyParameters(3, 5, 1, 200.0);
        var stateStore = new InMemoryStrategyStateStore();
        var positionStore = new InMemoryPositionStore();
        var strategy = new EmaCrossoverTradingStrategy(
                new EmaCrossoverEngine(),
                stateStore,
                positionStore,
                params
        );

        LocalDate date = LocalDate.of(2026, 4, 1);
        positionStore.save(new PositionSnapshot("SBER", 20L, 1L));
        RecommendationDecision closeLong = strategy.evaluate(
                candle(2L, date, TradingSessionPhase.FLATTEN, "281.40")
        );
        assertThat(closeLong.signal()).isEqualTo(RecommendationSignal.SELL);
        assertThat(closeLong.suggestedQuantity()).isEqualTo(2);
        assertThat(closeLong.confidence()).isEqualTo(1.0);
        assertThat(closeLong.metadata())
                .containsEntry("positionEffect", "CLOSE")
                .containsEntry("targetPosition", 0);

        positionStore.save(new PositionSnapshot("SBER", -10L, 3L));
        RecommendationDecision closeShort = strategy.evaluate(
                candle(4L, date, TradingSessionPhase.FLATTEN, "281.00")
        );
        assertThat(closeShort.signal()).isEqualTo(RecommendationSignal.BUY);
        assertThat(closeShort.suggestedQuantity()).isEqualTo(1);
        assertThat(closeShort.confidence()).isEqualTo(1.0);
        assertThat(closeShort.metadata())
                .containsEntry("positionEffect", "CLOSE")
                .containsEntry("targetPosition", 0);

        positionStore.save(new PositionSnapshot("SBER", 0L, 5L));
        RecommendationDecision flat = strategy.evaluate(
                candle(6L, date, TradingSessionPhase.FLATTEN, "281.00")
        );
        assertThat(flat.signal()).isEqualTo(RecommendationSignal.HOLD);
        assertThat(flat.suggestedQuantity()).isZero();
    }

    @Test
    void resetsIntradayIndicatorStateOnNewTradingDateAndProcessesWeekendCandles() {
        var params = new EmaStrategyParameters(3, 5, 1, 200.0);
        var strategy = new EmaCrossoverTradingStrategy(
                new EmaCrossoverEngine(),
                new InMemoryStrategyStateStore(),
                new InMemoryPositionStore(),
                params
        );

        // Суббота 2026-04-04 — свечи выходного дня не отбрасываются
        LocalDate saturday = LocalDate.of(2026, 4, 4);
        for (int i = 1; i <= 5; i++) {
            RecommendationDecision d = strategy.evaluate(
                    candle(i, saturday, TradingSessionPhase.MAIN_SESSION, "280.00")
            );
            assertThat(d.metadata()).containsEntry("tradingDate", "2026-04-04");
        }

        // Новая торговая дата (воскресенье 2026-04-05) заново начинает внутридневной прогрев
        LocalDate sunday = LocalDate.of(2026, 4, 5);
        RecommendationDecision nextDayFirst = strategy.evaluate(
                candle(6L, sunday, TradingSessionPhase.MAIN_SESSION, "285.00")
        );
        assertThat(nextDayFirst.signal()).isEqualTo(RecommendationSignal.HOLD);
        assertThat(nextDayFirst.metadata())
                .containsEntry("warmup", true)
                .containsEntry("candlesCollected", 1)
                .containsEntry("tradingDate", "2026-04-05");
    }
}
