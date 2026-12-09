package ru.ssp55.superstrategyservice.core.trading;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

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
}
