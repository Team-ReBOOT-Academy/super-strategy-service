package ru.ssp55.superstrategyservice.trading.port.in;

import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;

/**
 * Входящий порт приёма валидированной закрытой свечи из внешнего источника.
 */
public interface ReceiveMarketCandleUseCase {

    void handle(MarketCandle candle);
}
