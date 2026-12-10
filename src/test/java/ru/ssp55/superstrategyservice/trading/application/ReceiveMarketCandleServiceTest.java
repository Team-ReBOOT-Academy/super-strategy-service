package ru.ssp55.superstrategyservice.trading.application;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.trading.domain.model.Instrument;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ReceiveMarketCandleServiceTest {

    @Test
    void updatesRuntimeActivityCountersWhenCandleHandled() {
        var counters = new RuntimeActivityCounters();
        var useCase = new ReceiveMarketCandleService(counters);

        var candle = new MarketCandle(
                "candle-example-51",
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

        useCase.handle(candle);

        RuntimeActivityCounters.Snapshot snapshot = counters.snapshot();
        assertThat(snapshot.processedCandles()).isEqualTo(1L);
        assertThat(snapshot.lastProcessedSequenceNumber()).isEqualTo(51L);
    }
}
