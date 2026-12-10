package ru.ssp55.superstrategyservice.trading.domain.policy;


import ru.ssp55.superstrategyservice.trading.domain.model.DataQuality;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;

import java.util.Map;
import java.util.Objects;

/**
 * Базовая реализация стратегии для Задания 3: всегда формирует нейтральный сигнал {@code HOLD}
 * с нулевой уверенностью и нулевым количеством лотов.
 */
public class HoldTradingStrategy implements TradingStrategy {

    static final String DEFAULT_REASON =
            "Базовый режим HOLD: сквозная проверка контракта без открытия позиций.";

    @Override
    public RecommendationDecision evaluate(MarketCandle candle) {
        Objects.requireNonNull(candle, "candle must not be null");
        return new RecommendationDecision(
                RecommendationSignal.HOLD,
                0.0,
                0,
                DataQuality.OK,
                DEFAULT_REASON,
                Map.of()
        );
    }
}
