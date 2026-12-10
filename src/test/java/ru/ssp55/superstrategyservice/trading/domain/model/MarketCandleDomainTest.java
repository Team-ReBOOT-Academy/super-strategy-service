package ru.ssp55.superstrategyservice.trading.domain.model;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MarketCandleDomainTest {

    private static Instrument sampleInstrument() {
        return new Instrument("SBER", null, "RUB", 10);
    }

    @Test
    void validatesInstrumentAndStreamKey() {
        Instrument instrument = sampleInstrument();
        assertThat(instrument.figi()).isEmpty();

        assertThatThrownBy(() -> new Instrument(" ", "", "RUB", 10))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Instrument("SBER", "", "RUB", 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new CandleStreamKey(" ", "SBER"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void parsesTradingSessionPhaseSafely() {
        assertThat(TradingSessionPhase.fromString("main_session")).isEqualTo(TradingSessionPhase.MAIN_SESSION);
        assertThat(TradingSessionPhase.fromString("FLATTEN")).isEqualTo(TradingSessionPhase.FLATTEN);
        assertThat(TradingSessionPhase.fromString(null)).isEqualTo(TradingSessionPhase.UNKNOWN);
        assertThat(TradingSessionPhase.fromString("UNEXPECTED_PHASE")).isEqualTo(TradingSessionPhase.UNKNOWN);
    }

    @Test
    void validatesCandlePriceInvariantsAndBuildsStreamKey() {
        var candle = new MarketCandle(
                "evt-1",
                Instant.parse("2026-10-14T08:00:00Z"),
                "run-1-SBER-51",
                "1.0",
                "run-1",
                sampleInstrument(),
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

        assertThat(candle.streamKey()).isEqualTo(new CandleStreamKey("run-1", "SBER"));

        assertThatThrownBy(() -> new MarketCandle(
                "evt-1",
                Instant.parse("2026-10-14T08:00:00Z"),
                "corr",
                "1.0",
                "run-1",
                sampleInstrument(),
                "1m",
                51L,
                Instant.parse("2026-04-01T08:00:00Z"),
                null,
                null,
                new BigDecimal("281.10"),
                new BigDecimal("280.00"),
                new BigDecimal("281.00"),
                new BigDecimal("281.40"),
                10L,
                false
        )).isInstanceOf(IllegalArgumentException.class);

        assertThatThrownBy(() -> new MarketCandle(
                "evt-1",
                Instant.parse("2026-10-14T08:00:00Z"),
                "corr",
                "1.0",
                "run-1",
                sampleInstrument(),
                "1m",
                51L,
                Instant.parse("2026-04-01T08:00:00Z"),
                null,
                null,
                BigDecimal.ZERO,
                new BigDecimal("281.80"),
                new BigDecimal("280.90"),
                new BigDecimal("281.40"),
                10L,
                false
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void buildsRecommendationLinkedCausallyToCandle() {
        var candle = new MarketCandle(
                "src-evt-7",
                Instant.parse("2026-10-14T08:00:00Z"),
                "corr-7",
                "1.0",
                "run-1",
                sampleInstrument(),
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
        var decision = new RecommendationDecision(
                RecommendationSignal.BUY,
                0.85,
                2,
                DataQuality.OK,
                "EMA crossover",
                Map.of("strategy", "EMA_CROSSOVER")
        );

        TradeRecommendation recommendation = TradeRecommendation.forCandle(
                candle,
                decision,
                "rec-evt-7",
                "rec-id-7",
                Instant.parse("2026-10-14T08:00:01Z"),
                4L
        );

        assertThat(recommendation.sourceEventId()).isEqualTo("src-evt-7");
        assertThat(recommendation.causationId()).isEqualTo("src-evt-7");
        assertThat(recommendation.correlationId()).isEqualTo("corr-7");
        assertThat(recommendation.instrument()).isEqualTo("SBER");
        assertThat(recommendation.sequenceNumber()).isEqualTo(51L);
        assertThat(recommendation.signal()).isEqualTo(RecommendationSignal.BUY);
        assertThat(recommendation.suggestedQuantity()).isEqualTo(2);
    }

    @Test
    void evaluatesExecutionOutcomeTargetAndPositionFreshness() {
        var identity = new ServiceIdentity(
                "acc-1",
                "Roman",
                "MPB-401",
                "strat-1",
                "Multi",
                "svc-1",
                "secret",
                "desc"
        );
        var executed = new ExecutionResultOutcome(
                "exec-1",
                "acc-1",
                "strat-1",
                "SBER",
                42L,
                ExecutionResultStatus.EXECUTED,
                20L
        );
        var foreign = new ExecutionResultOutcome(
                "exec-2",
                "other-acc",
                "strat-1",
                "SBER",
                43L,
                ExecutionResultStatus.REJECTED,
                0L
        );

        assertThat(executed.belongsTo(identity)).isTrue();
        assertThat(executed.isExecuted()).isTrue();
        assertThat(foreign.belongsTo(identity)).isFalse();
        assertThat(foreign.isExecuted()).isFalse();

        PositionSnapshot snapshot = PositionSnapshot.fromExecution(executed);
        assertThat(snapshot.instrument()).isEqualTo("SBER");
        assertThat(snapshot.positionQuantity()).isEqualTo(20L);
        assertThat(snapshot.isNewerThan(41L)).isTrue();
        assertThat(snapshot.isNewerThan(42L)).isFalse();
        assertThat(snapshot.isNewerThan(43L)).isFalse();
    }
}
