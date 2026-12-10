package ru.ssp55.superstrategyservice.trading.domain.policy;


import ru.ssp55.superstrategyservice.trading.domain.model.DataQuality;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;
import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HoldTradingStrategyTest {

    private static MarketCandle sampleCandle() {
        return new MarketCandle(
                "candle-1",
                Instant.parse("2026-10-14T08:00:00Z"),
                "corr-1",
                "1.0",
                "run-1",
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
    void holdStrategyAlwaysReturnsHoldWithZeroConfidenceAndQuantity() {
        var strategy = new HoldTradingStrategy();

        RecommendationDecision decision = strategy.evaluate(sampleCandle());

        assertThat(decision.signal()).isEqualTo(RecommendationSignal.HOLD);
        assertThat(decision.confidence()).isZero();
        assertThat(decision.suggestedQuantity()).isZero();
        assertThat(decision.dataQuality()).isEqualTo(DataQuality.OK);
        assertThat(decision.reason()).isNotBlank();
        assertThat(decision.metadata()).isEmpty();
    }

    @Test
    void validatesRecommendationDecisionInvariants() {
        assertThatThrownBy(() -> new RecommendationDecision(
                RecommendationSignal.BUY, -0.1, 1, DataQuality.OK, "bad", Map.of()
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new RecommendationDecision(
                RecommendationSignal.BUY, 1.1, 1, DataQuality.OK, "bad", Map.of()
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new RecommendationDecision(
                RecommendationSignal.BUY, Double.NaN, 1, DataQuality.OK, "bad", Map.of()
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new RecommendationDecision(
                RecommendationSignal.HOLD, 0.0, 1, DataQuality.OK, "bad", Map.of()
        )).isInstanceOf(IllegalArgumentException.class);
    }
}
