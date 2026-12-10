package ru.ssp55.superstrategyservice.trading.port.in;

import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;

/**
 * Порт уведомления подписчиков о поступлении валидной закрытой свечи.
 */
@FunctionalInterface
public interface ProcessMarketCandleUseCase {

    void onCandle(MarketCandle candle);
}
