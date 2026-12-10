package ru.ssp55.superstrategyservice.trading.application;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.trading.domain.model.PositionSnapshot;
import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;
import ru.ssp55.superstrategyservice.trading.port.in.RestoreStrategyStateUseCase;
import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;
import ru.ssp55.superstrategyservice.trading.port.out.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.trading.port.out.StrategyStateStore;

import java.util.List;
import java.util.Objects;

/**
 * Сценарий восстановления окна свечей, состояния индикаторов, позиций и последнего
 * обработанного {@code sequenceNumber} из долговременного хранилища при старте сервиса.
 */
@Slf4j
public class RestoreStrategyStateService implements RestoreStrategyStateUseCase {

    private final StrategyStateStore strategyStateStore;
    private final PositionStore positionStore;
    private final RecommendationPersistencePort persistencePort;
    private final RuntimeActivityCounters counters;

    public RestoreStrategyStateService(
            StrategyStateStore strategyStateStore,
            PositionStore positionStore,
            RecommendationPersistencePort persistencePort,
            RuntimeActivityCounters counters
    ) {
        this.strategyStateStore = Objects.requireNonNull(strategyStateStore, "strategyStateStore must not be null");
        this.positionStore = Objects.requireNonNull(positionStore, "positionStore must not be null");
        this.persistencePort = Objects.requireNonNull(persistencePort, "persistencePort must not be null");
        this.counters = Objects.requireNonNull(counters, "counters must not be null");
    }

    @Override
    public StateRecoverySummary restore() {
        List<StreamIndicatorState> streams = strategyStateStore.findAll();
        List<PositionSnapshot> positions = positionStore.findAll();
        RecommendationPersistencePort.PersistenceRecoveryStats stats = persistencePort.loadRecoveryStats();

        Long maxStreamSequence = streams.stream()
                .map(StreamIndicatorState::lastSequenceNumber)
                .filter(Objects::nonNull)
                .max(Long::compareTo)
                .orElse(null);

        Long maxSequence = maxLong(maxStreamSequence, stats.lastSequenceNumber());
        counters.restoreLastSequenceNumber(maxSequence);

        log.atInfo()
                .addKeyValue("restoredStreams", streams.size())
                .addKeyValue("restoredPositions", positions.size())
                .addKeyValue("persistedCandles", stats.candlesCount())
                .addKeyValue("persistedRecommendations", stats.recommendationsCount())
                .addKeyValue("lastProcessedSequenceNumber", maxSequence)
                .log("Restored strategy state from persistence");

        return new StateRecoverySummary(
                streams.size(),
                positions.size(),
                stats.candlesCount(),
                stats.recommendationsCount(),
                maxSequence
        );
    }

    private static Long maxLong(Long first, Long second) {
        if (first == null) {
            return second;
        }
        if (second == null) {
            return first;
        }
        return Math.max(first, second);
    }
}
