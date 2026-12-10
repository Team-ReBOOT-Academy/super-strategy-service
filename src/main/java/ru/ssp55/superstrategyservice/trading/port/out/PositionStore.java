package ru.ssp55.superstrategyservice.trading.port.out;

import ru.ssp55.superstrategyservice.trading.domain.model.PositionSnapshot;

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
