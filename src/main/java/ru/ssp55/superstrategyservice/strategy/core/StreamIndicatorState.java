package ru.ssp55.superstrategyservice.strategy.core;

import ru.ssp55.superstrategyservice.market.core.CandleStreamKey;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/**
 * Состояние окна свечей и скользящих средних для конкретной пары {@code runId + ticker}.
 */
public record StreamIndicatorState(
        CandleStreamKey streamKey,
        LocalDate tradingDate,
        Long lastSequenceNumber,
        List<BigDecimal> recentCloses,
        BigDecimal fastEma,
        BigDecimal slowEma,
        BigDecimal prevFastEma,
        BigDecimal prevSlowEma
) {

    public StreamIndicatorState {
        Objects.requireNonNull(streamKey, "streamKey must not be null");
        recentCloses = recentCloses == null ? List.of() : List.copyOf(recentCloses);
    }
}
