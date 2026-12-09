package ru.ssp55.superstrategyservice.port.in;

import ru.ssp55.superstrategyservice.core.trading.MarketCandle;

/**
 * Порт уведомления подписчиков о поступлении валидной закрытой свечи.
 */
@FunctionalInterface
public interface ProcessMarketCandleUseCase {

    void onCandle(MarketCandle candle);
}
