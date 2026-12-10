package ru.ssp55.superstrategyservice.trading.adapter.in.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.time.Instant;
import java.time.LocalDate;

/**
 * JSON payload события {@code market.candle.closed}. Цены передаются строками для точного разбора в {@code BigDecimal}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CandleClosedPayloadDto(
        String runId,
        String groupId,
        InstrumentDto instrument,
        String timeframe,
        Long sequenceNumber,
        Instant candleTime,
        LocalDate tradingDate,
        String sessionPhase,
        String open,
        String high,
        String low,
        String close,
        Long volume,
        Boolean isWarmup
) {
}
