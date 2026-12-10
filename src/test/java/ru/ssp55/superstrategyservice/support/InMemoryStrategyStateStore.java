package ru.ssp55.superstrategyservice.support;

import ru.ssp55.superstrategyservice.trading.domain.model.CandleStreamKey;
import ru.ssp55.superstrategyservice.trading.port.out.StrategyStateStore;
import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Потокобезопасное хранилище окна свечей и состояния индикаторов в памяти.
 */
public class InMemoryStrategyStateStore implements StrategyStateStore {

    private final Map<CandleStreamKey, StreamIndicatorState> storage = new ConcurrentHashMap<>();

    @Override
    public Optional<StreamIndicatorState> findByStreamKey(CandleStreamKey key) {
        Objects.requireNonNull(key, "key must not be null");
        return Optional.ofNullable(storage.get(key));
    }

    @Override
    public List<StreamIndicatorState> findAll() {
        return List.copyOf(storage.values());
    }

    @Override
    public void save(StreamIndicatorState state) {
        Objects.requireNonNull(state, "state must not be null");
        storage.put(state.streamKey(), state);
    }
}
