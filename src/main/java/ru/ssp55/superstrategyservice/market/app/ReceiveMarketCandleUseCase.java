package ru.ssp55.superstrategyservice.market.app;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.market.core.MarketCandle;
import ru.ssp55.superstrategyservice.shared.core.RuntimeActivityCounters;

import java.util.Objects;

/**
 * Сценарий приёма закрытой свечи: обновление счётчиков активности и структурированное логирование.
 */
@Slf4j
public class ReceiveMarketCandleUseCase {

    private final RuntimeActivityCounters counters;

    public ReceiveMarketCandleUseCase(RuntimeActivityCounters counters) {
        this.counters = Objects.requireNonNull(counters, "counters must not be null");
    }

    public void handle(MarketCandle candle) {
        Objects.requireNonNull(candle, "candle must not be null");
        counters.recordCandleProcessed(candle.sequenceNumber());

        log.atInfo()
                .addKeyValue("eventId", candle.eventId())
                .addKeyValue("correlationId", candle.correlationId())
                .addKeyValue("runId", candle.runId())
                .addKeyValue("ticker", candle.instrument().ticker())
                .addKeyValue("timeframe", candle.timeframe())
                .addKeyValue("sequenceNumber", candle.sequenceNumber())
                .addKeyValue("candleTime", candle.candleTime())
                .addKeyValue("tradingDate", candle.tradingDate())
                .addKeyValue("sessionPhase", candle.sessionPhase())
                .addKeyValue("open", candle.open())
                .addKeyValue("high", candle.high())
                .addKeyValue("low", candle.low())
                .addKeyValue("close", candle.close())
                .addKeyValue("volume", candle.volume())
                .log("Received closed market candle");
    }
}
