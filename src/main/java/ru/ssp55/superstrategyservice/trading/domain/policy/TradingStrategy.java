package ru.ssp55.superstrategyservice.trading.domain.policy;


import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;

/**
 * Единый интерфейс торговой стратегии (позволяет заменять алгоритм без изменения инфраструктуры).
 */
public interface TradingStrategy {

    RecommendationDecision evaluate(MarketCandle candle);
}
