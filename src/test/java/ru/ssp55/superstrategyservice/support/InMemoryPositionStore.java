package ru.ssp55.superstrategyservice.support;

import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;
import ru.ssp55.superstrategyservice.trading.domain.model.PositionSnapshot;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Потокобезопасное хранилище открытых позиций в памяти.
 */
public class InMemoryPositionStore implements PositionStore {

    private final Map<String, PositionSnapshot> storage = new ConcurrentHashMap<>();

    @Override
    public Optional<PositionSnapshot> findByInstrument(String instrument) {
        if (instrument == null || instrument.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(storage.get(instrument.trim()));
    }

    @Override
    public List<PositionSnapshot> findAll() {
        return List.copyOf(storage.values());
    }

    @Override
    public void save(PositionSnapshot position) {
        Objects.requireNonNull(position, "position must not be null");
        storage.put(position.instrument(), position);
    }
}
