package ru.ssp55.superstrategyservice.trading.application;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.trading.domain.policy.HoldTradingStrategy;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;
import ru.ssp55.superstrategyservice.trading.domain.policy.TradingStrategy;
import ru.ssp55.superstrategyservice.support.InMemoryPositionStore;
import ru.ssp55.superstrategyservice.support.InMemoryStrategyStateStore;
import ru.ssp55.superstrategyservice.trading.domain.model.ActiveStrategyStatus;
import ru.ssp55.superstrategyservice.trading.domain.policy.AlternatingTestTradingStrategy;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaCrossoverEngine;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaStrategyParameters;
import ru.ssp55.superstrategyservice.trading.domain.model.StrategyType;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SwitchableTradingStrategyTest {

    private static MarketCandle sampleCandle(long seq) {
        return new MarketCandle(
                "evt-" + seq,
                Instant.parse("2026-12-09T10:00:00Z").plusSeconds(seq * 60),
                "corr-" + seq,
                "1.0",
                "run-switch",
                new Instrument("SBER", "", "RUB", 10),
                "1m",
                seq,
                Instant.parse("2026-12-09T10:00:00Z").plusSeconds(seq * 60),
                LocalDate.of(2026, 12, 9),
                TradingSessionPhase.MAIN_SESSION,
                new BigDecimal("280.00"),
                new BigDecimal("280.50"),
                new BigDecimal("279.80"),
                new BigDecimal("280.20"),
                1000L,
                false
        );
    }

    @Test
    void switchesStrategiesAtRuntimeWithoutRestart() {
        Map<StrategyType, TradingStrategy> strategies = Map.of(
                StrategyType.EMA_CROSSOVER, new EmaCrossoverTradingStrategy(
                        new EmaCrossoverEngine(),
                        new InMemoryStrategyStateStore(),
                        new InMemoryPositionStore(),
                        EmaStrategyParameters.defaults()
                ),
                StrategyType.HOLD, new HoldTradingStrategy(),
                StrategyType.ALTERNATING, new AlternatingTestTradingStrategy(1)
        );
        var switchable = new SwitchableTradingStrategy(strategies, StrategyType.EMA_CROSSOVER);

        assertThat(switchable.getActiveStrategy().activeStrategy()).isEqualTo(StrategyType.EMA_CROSSOVER);
        assertThat(switchable.evaluate(sampleCandle(1)).signal()).isEqualTo(RecommendationSignal.HOLD);

        ActiveStrategyStatus switchedToAlt = switchable.switchStrategy(StrategyType.ALTERNATING);
        assertThat(switchedToAlt.activeStrategy()).isEqualTo(StrategyType.ALTERNATING);
        assertThat(switchable.evaluate(sampleCandle(2)).signal()).isEqualTo(RecommendationSignal.BUY);
        assertThat(switchable.evaluate(sampleCandle(3)).signal()).isEqualTo(RecommendationSignal.SELL);

        ActiveStrategyStatus switchedToHold = switchable.switchStrategy(StrategyType.HOLD);
        assertThat(switchedToHold.activeStrategy()).isEqualTo(StrategyType.HOLD);
        assertThat(switchable.evaluate(sampleCandle(4)).signal()).isEqualTo(RecommendationSignal.HOLD);
    }
}
