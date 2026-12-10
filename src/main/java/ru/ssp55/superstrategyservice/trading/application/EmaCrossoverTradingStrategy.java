package ru.ssp55.superstrategyservice.trading.application;

import ru.ssp55.superstrategyservice.trading.domain.model.CandleStreamKey;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.policy.TradingStrategy;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaCrossoverEngine;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaStrategyParameters;
import ru.ssp55.superstrategyservice.trading.domain.model.PositionSnapshot;
import ru.ssp55.superstrategyservice.trading.domain.model.StrategyEvaluationResult;
import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;
import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;
import ru.ssp55.superstrategyservice.trading.port.out.StrategyStateStore;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Прикладной фасад стратегии {@code EMA Crossover (9/21)}, связывающий чистый движок
 * с портами хранения окна свечей и открытых позиций.
 */
public class EmaCrossoverTradingStrategy implements TradingStrategy {

    private final EmaCrossoverEngine engine;
    private final StrategyStateStore stateStore;
    private final PositionStore positionStore;
    private final EmaStrategyParameters parameters;
    private final Map<CandleStreamKey, Object> streamLocks = new ConcurrentHashMap<>();

    public EmaCrossoverTradingStrategy(
            EmaCrossoverEngine engine,
            StrategyStateStore stateStore,
            PositionStore positionStore,
            EmaStrategyParameters parameters
    ) {
        this.engine = Objects.requireNonNull(engine, "engine must not be null");
        this.stateStore = Objects.requireNonNull(stateStore, "stateStore must not be null");
        this.positionStore = Objects.requireNonNull(positionStore, "positionStore must not be null");
        this.parameters = Objects.requireNonNull(parameters, "parameters must not be null");
    }

    @Override
    public RecommendationDecision evaluate(MarketCandle candle) {
        Objects.requireNonNull(candle, "candle must not be null");
        CandleStreamKey streamKey = candle.streamKey();
        Object lock = streamLocks.computeIfAbsent(streamKey, k -> new Object());
        synchronized (lock) {
            StreamIndicatorState currentState = stateStore.findByStreamKey(streamKey).orElse(null);
            long currentPositionShares = positionStore.findByInstrument(candle.instrument().ticker())
                    .map(PositionSnapshot::positionQuantity)
                    .orElse(0L);

            StrategyEvaluationResult result = engine.evaluate(
                    candle,
                    currentState,
                    currentPositionShares,
                    parameters
            );
            stateStore.save(result.nextState());
            return result.decision();
        }
    }
}
