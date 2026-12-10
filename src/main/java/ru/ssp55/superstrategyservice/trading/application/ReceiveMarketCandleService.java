package ru.ssp55.superstrategyservice.trading.application;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.port.in.ProcessMarketCandleUseCase;
import ru.ssp55.superstrategyservice.trading.port.in.ReceiveMarketCandleUseCase;

import java.util.List;
import java.util.Objects;

/**
 * Сценарий приёма закрытой свечи: обновление счётчиков активности,
 * структурированное логирование и передача свечи зарегистрированным обработчикам.
 */
@Slf4j
public class ReceiveMarketCandleService implements ReceiveMarketCandleUseCase {

    private final RuntimeActivityCounters counters;
    private final List<ProcessMarketCandleUseCase> handlers;

    public ReceiveMarketCandleService(RuntimeActivityCounters counters) {
        this(counters, List.of());
    }

    public ReceiveMarketCandleService(RuntimeActivityCounters counters, List<ProcessMarketCandleUseCase> handlers) {
        this.counters = Objects.requireNonNull(counters, "counters must not be null");
        this.handlers = handlers == null ? List.of() : List.copyOf(handlers);
    }

    @Override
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

        for (ProcessMarketCandleUseCase handler : handlers) {
            handler.onCandle(candle);
        }
    }
}
