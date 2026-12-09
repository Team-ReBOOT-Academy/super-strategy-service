package ru.ssp55.superstrategyservice.port.in;

import ru.ssp55.superstrategyservice.core.trading.MarketCandle;

/**
 * Входящий порт приёма валидированной закрытой свечи из внешнего источника.
 */
public interface ReceiveMarketCandleUseCase {

    void handle(MarketCandle candle);
}
