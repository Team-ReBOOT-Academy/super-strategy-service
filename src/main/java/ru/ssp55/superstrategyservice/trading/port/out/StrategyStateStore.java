package ru.ssp55.superstrategyservice.trading.port.out;

import ru.ssp55.superstrategyservice.trading.domain.model.CandleStreamKey;
import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;

import java.util.List;
import java.util.Optional;

/**
 * Порт хранения окна свечей и состояния индикаторов по ключу {@code runId + ticker}.
 * На этапах 1–4 используется {@code InMemory}-адаптер, на этапе 5 — PostgreSQL.
 */
public interface StrategyStateStore {

    Optional<StreamIndicatorState> findByStreamKey(CandleStreamKey key);

    List<StreamIndicatorState> findAll();

    void save(StreamIndicatorState state);
}
