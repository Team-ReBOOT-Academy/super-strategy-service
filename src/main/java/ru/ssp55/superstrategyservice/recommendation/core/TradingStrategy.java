package ru.ssp55.superstrategyservice.recommendation.core;

import ru.ssp55.superstrategyservice.market.core.MarketCandle;

/**
 * Единый интерфейс торговой стратегии (позволяет заменять алгоритм без изменения инфраструктуры).
 */
public interface TradingStrategy {

    RecommendationDecision evaluate(MarketCandle candle);
}
