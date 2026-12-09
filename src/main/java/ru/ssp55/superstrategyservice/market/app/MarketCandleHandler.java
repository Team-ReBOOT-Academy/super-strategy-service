package ru.ssp55.superstrategyservice.market.app;

import ru.ssp55.superstrategyservice.market.core.MarketCandle;

/**
 * Порт уведомления подписчиков о поступлении валидной закрытой свечи.
 */
@FunctionalInterface
public interface MarketCandleHandler {

    void onCandle(MarketCandle candle);
}
