package ru.ssp55.superstrategyservice.strategy.app;

import ru.ssp55.superstrategyservice.strategy.core.PositionSnapshot;

import java.util.List;
import java.util.Optional;

/**
 * Порт хранения текущей подтверждённой позиции по инструменту.
 */
public interface PositionStore {

    Optional<PositionSnapshot> findByInstrument(String instrument);

    List<PositionSnapshot> findAll();

    void save(PositionSnapshot position);
}
