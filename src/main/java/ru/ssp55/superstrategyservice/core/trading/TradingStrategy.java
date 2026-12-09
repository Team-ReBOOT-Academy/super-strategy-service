package ru.ssp55.superstrategyservice.core.trading;

import ru.ssp55.superstrategyservice.core.trading.MarketCandle;

/**
 * Единый интерфейс торговой стратегии (позволяет заменять алгоритм без изменения инфраструктуры).
 */
public interface TradingStrategy {

    RecommendationDecision evaluate(MarketCandle candle);
}
