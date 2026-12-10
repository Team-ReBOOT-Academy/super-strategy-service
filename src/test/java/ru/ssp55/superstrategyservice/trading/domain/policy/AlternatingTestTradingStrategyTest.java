package ru.ssp55.superstrategyservice.trading.domain.policy;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.trading.domain.model.DataQuality;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class AlternatingTestTradingStrategyTest {

    private static MarketCandle candle(String runId, String ticker, long seq) {
        return new MarketCandle(
                "evt-" + runId + "-" + ticker + "-" + seq,
                Instant.parse("2026-12-09T18:00:00Z").plusSeconds(seq * 60),
                "corr-" + seq,
                "1.0",
                runId,
                new Instrument(ticker, "", "RUB", 10),
                "1m",
                seq,
                Instant.parse("2026-12-09T18:00:00Z").plusSeconds(seq * 60),
                LocalDate.of(2026, 12, 9),
                TradingSessionPhase.OUTSIDE_MAIN_SESSION,
                new BigDecimal("280.00"),
                new BigDecimal("280.50"),
                new BigDecimal("279.80"),
                new BigDecimal("280.20"),
                500L,
                false
        );
    }

    @Test
    void alternatesBuyAndSellPerStreamOnEveryTick() {
        var strategy = new AlternatingTestTradingStrategy(1);

        RecommendationDecision sber1 = strategy.evaluate(candle("run-1", "SBER", 1));
        RecommendationDecision sber2 = strategy.evaluate(candle("run-1", "SBER", 2));
        RecommendationDecision sber3 = strategy.evaluate(candle("run-1", "SBER", 3));
        RecommendationDecision gazp1 = strategy.evaluate(candle("run-1", "GAZP", 3));
        RecommendationDecision sber4 = strategy.evaluate(candle("run-1", "SBER", 4));

        assertThat(sber1.signal()).isEqualTo(RecommendationSignal.BUY);
        assertThat(sber2.signal()).isEqualTo(RecommendationSignal.SELL);
        assertThat(sber3.signal()).isEqualTo(RecommendationSignal.BUY);
        assertThat(sber4.signal()).isEqualTo(RecommendationSignal.SELL);
        assertThat(gazp1.signal()).isEqualTo(RecommendationSignal.BUY);

        assertThat(sber1.confidence()).isEqualTo(0.75);
        assertThat(sber1.suggestedQuantity()).isEqualTo(1);
        assertThat(sber1.dataQuality()).isEqualTo(DataQuality.OK);
        assertThat(sber1.reason()).contains("ALTERNATING").contains("шаг #1");
        assertThat(sber1.metadata())
                .containsEntry("strategy", "ALTERNATING")
                .containsEntry("step", 1L)
                .containsEntry("sessionPhase", "OUTSIDE_MAIN_SESSION");
    }
}
