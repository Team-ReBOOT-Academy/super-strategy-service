package ru.ssp55.superstrategyservice.application.trading;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.core.trading.MarketCandle;
import ru.ssp55.superstrategyservice.core.trading.RecommendationDecision;
import ru.ssp55.superstrategyservice.core.trading.TradingStrategy;
import ru.ssp55.superstrategyservice.core.trading.ActiveStrategyStatus;
import ru.ssp55.superstrategyservice.core.trading.StrategyType;
import ru.ssp55.superstrategyservice.port.in.ManageActiveStrategyUseCase;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Потокобезопасный делегат, позволяющий переключать активную торговую стратегию без перезапуска сервиса.
 */
@Slf4j
public class SwitchableTradingStrategy implements TradingStrategy, ManageActiveStrategyUseCase {

    private final Map<StrategyType, TradingStrategy> strategies;
    private final AtomicReference<StrategyType> activeType;

    public SwitchableTradingStrategy(
            Map<StrategyType, TradingStrategy> strategies,
            StrategyType initialStrategy
    ) {
        Objects.requireNonNull(strategies, "strategies must not be null");
        Objects.requireNonNull(initialStrategy, "initialStrategy must not be null");
        if (!strategies.containsKey(initialStrategy)) {
            throw new IllegalArgumentException("No strategy registered for initial type: " + initialStrategy);
        }
        var copy = new EnumMap<StrategyType, TradingStrategy>(StrategyType.class);
        copy.putAll(strategies);
        this.strategies = Map.copyOf(copy);
        this.activeType = new AtomicReference<>(initialStrategy);
    }

    @Override
    public RecommendationDecision evaluate(MarketCandle candle) {
        StrategyType current = activeType.get();
        return strategies.get(current).evaluate(candle);
    }

    @Override
    public ActiveStrategyStatus getActiveStrategy() {
        return new ActiveStrategyStatus(activeType.get(), List.of(StrategyType.values()));
    }

    @Override
    public ActiveStrategyStatus switchStrategy(StrategyType nextType) {
        Objects.requireNonNull(nextType, "nextType must not be null");
        if (!strategies.containsKey(nextType)) {
            throw new IllegalArgumentException("Strategy not registered: " + nextType);
        }
        StrategyType previous = activeType.getAndSet(nextType);
        if (previous != nextType) {
            log.atInfo()
                    .addKeyValue("previousStrategy", previous)
                    .addKeyValue("activeStrategy", nextType)
                    .log("Switched active trading strategy");
        }
        return getActiveStrategy();
    }
}
