package ru.ssp55.superstrategyservice.market.adapter;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * JSON-представление сведений об инструменте внутри события {@code market.candle.closed}.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record InstrumentDto(
        String ticker,
        String figi,
        String currency,
        Integer lotSize
) {
}
