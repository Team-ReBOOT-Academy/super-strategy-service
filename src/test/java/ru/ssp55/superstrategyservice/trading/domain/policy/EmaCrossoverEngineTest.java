package ru.ssp55.superstrategyservice.trading.domain.policy;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.trading.domain.model.DataQuality;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;
import ru.ssp55.superstrategyservice.support.InMemoryPositionStore;
import ru.ssp55.superstrategyservice.support.InMemoryStrategyStateStore;
import ru.ssp55.superstrategyservice.trading.application.EmaCrossoverTradingStrategy;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class EmaCrossoverEngineTest {

    private static MarketCandle candle(String runId, String ticker, long seq, String closePrice) {
        return new MarketCandle(
                "evt-" + runId + "-" + ticker + "-" + seq,
                Instant.parse("2026-04-01T08:00:00Z").plusSeconds(seq * 60),
                "corr-" + seq,
                "1.0",
                runId,
                new Instrument(ticker, "", "RUB", 10),
                "1m",
                seq,
                Instant.parse("2026-04-01T08:00:00Z").plusSeconds(seq * 60),
                LocalDate.of(2026, 4, 1),
                TradingSessionPhase.MAIN_SESSION,
                new BigDecimal(closePrice),
                new BigDecimal(closePrice),
                new BigDecimal(closePrice),
                new BigDecimal(closePrice),
                1000L,
                false
        );
    }

    private static EmaCrossoverTradingStrategy newStrategy(EmaStrategyParameters params) {
        return new EmaCrossoverTradingStrategy(
                new EmaCrossoverEngine(),
                new InMemoryStrategyStateStore(),
                new InMemoryPositionStore(),
                params
        );
    }

    @Test
    void returnsHoldWithWarmupMetadataUntilSlowPeriodCandlesCollected() {
        var strategy = newStrategy(EmaStrategyParameters.defaults());

        for (int i = 1; i <= 20; i++) {
            RecommendationDecision decision = strategy.evaluate(candle("run-1", "SBER", i, "280.00"));
            assertThat(decision.signal()).isEqualTo(RecommendationSignal.HOLD);
            assertThat(decision.confidence()).isZero();
            assertThat(decision.suggestedQuantity()).isZero();
            assertThat(decision.metadata()).containsEntry("warmup", true);
            assertThat(decision.metadata()).containsEntry("candlesCollected", i);
            assertThat(decision.metadata()).containsEntry("requiredCandles", 21);
        }

        RecommendationDecision ready = strategy.evaluate(candle("run-1", "SBER", 21, "280.00"));
        assertThat(ready.signal()).isEqualTo(RecommendationSignal.HOLD);
        assertThat(ready.metadata()).doesNotContainKey("warmup");
        assertThat(ready.metadata()).containsKeys("fastEma", "slowEma");
    }

    @Test
    void emitsBuyOnBullishCrossoverAndSellOnBearishCrossover() {
        var params = new EmaStrategyParameters(3, 5, 2, 200.0);
        var strategy = newStrategy(params);

        // Нисходящая серия для прогрева: fast EMA окажется ниже slow EMA
        double[] prices = {100, 99, 98, 97, 96, 95, 108, 115, 116, 102, 92};
        List<RecommendationSignal> signals = new ArrayList<>();
        List<RecommendationDecision> decisions = new ArrayList<>();

        for (int i = 0; i < prices.length; i++) {
            RecommendationDecision d = strategy.evaluate(
                    candle("run-1", "SBER", i + 1L, String.format("%.2f", prices[i]).replace(',', '.'))
            );
            signals.add(d.signal());
            decisions.add(d);
            assertThat(d.confidence()).isBetween(0.0, 1.0);
        }

        assertThat(signals).contains(RecommendationSignal.BUY, RecommendationSignal.SELL, RecommendationSignal.HOLD);

        RecommendationDecision buy = decisions.stream()
                .filter(d -> d.signal() == RecommendationSignal.BUY)
                .findFirst()
                .orElseThrow();
        assertThat(buy.suggestedQuantity()).isEqualTo(2);
        assertThat(buy.confidence()).isBetween(0.1, 1.0);
        assertThat(buy.reason()).contains("снизу вверх");
        assertThat(buy.metadata()).containsKeys("fastEma", "slowEma", "prevFastEma", "prevSlowEma");

        RecommendationDecision sell = decisions.stream()
                .filter(d -> d.signal() == RecommendationSignal.SELL)
                .findFirst()
                .orElseThrow();
        assertThat(sell.suggestedQuantity()).isEqualTo(2);
        assertThat(sell.confidence()).isBetween(0.1, 1.0);
        assertThat(sell.reason()).contains("сверху вниз");
    }

    @Test
    void producesDeterministicDecisionsAndIsolatesStreams() {
        var params = new EmaStrategyParameters(3, 5, 1, 200.0);
        var s1 = newStrategy(params);
        var s2 = newStrategy(params);

        String[] sberPrices = {"100", "99", "98", "97", "96", "105", "112", "109", "95"};
        List<RecommendationDecision> firstRun = new ArrayList<>();
        List<RecommendationDecision> secondRun = new ArrayList<>();

        for (int i = 0; i < sberPrices.length; i++) {
            firstRun.add(s1.evaluate(candle("run-1", "SBER", i + 1L, sberPrices[i])));

            // Во втором запуске перемешиваем поток с другим инструментом и другим runId
            s2.evaluate(candle("run-1", "GAZP", i + 1L, "200"));
            s2.evaluate(candle("run-2", "SBER", i + 1L, "300"));
            secondRun.add(s2.evaluate(candle("run-1", "SBER", i + 1L, sberPrices[i])));
        }

        assertThat(secondRun).isEqualTo(firstRun);
    }

    @Test
    void marksOutOfOrderCandleAsDegradedHoldWithoutCorruptingWindow() {
        var params = new EmaStrategyParameters(3, 5, 1, 200.0);
        var strategy = newStrategy(params);

        for (int i = 1; i <= 5; i++) {
            strategy.evaluate(candle("run-1", "SBER", i, "100.00"));
        }

        RecommendationDecision outOfOrder = strategy.evaluate(candle("run-1", "SBER", 4L, "50.00"));
        assertThat(outOfOrder.signal()).isEqualTo(RecommendationSignal.HOLD);
        assertThat(outOfOrder.dataQuality()).isEqualTo(DataQuality.DEGRADED);
        assertThat(outOfOrder.suggestedQuantity()).isZero();
        assertThat(outOfOrder.metadata()).containsEntry("outOfOrder", true);
    }
}
