package ru.ssp55.superstrategyservice.strategy.app;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.app.TransactionRunner;
import ru.ssp55.superstrategyservice.strategy.adapter.InMemoryProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.strategy.core.ExecutionResultOutcome;
import ru.ssp55.superstrategyservice.strategy.core.ExecutionResultStatus;
import ru.ssp55.superstrategyservice.strategy.core.PositionSnapshot;

import java.util.Objects;
import java.util.Optional;

/**
 * Обновляет известную сервису позицию по инструменту строго по фактическим
 * результатам исполнения ({@code EXECUTED}), отбрасывая чужие, дублирующиеся и устаревшие события.
 */
@Slf4j
public class UpdatePositionFromResultUseCase {

    private final ServiceIdentity identity;
    private final PositionStore positionStore;
    private final ProcessedExecutionResultStore processedStore;
    private final TransactionRunner transactionRunner;

    public UpdatePositionFromResultUseCase(ServiceIdentity identity, PositionStore positionStore) {
        this(
                identity,
                positionStore,
                new InMemoryProcessedExecutionResultStore(),
                TransactionRunner.direct()
        );
    }

    public UpdatePositionFromResultUseCase(
            ServiceIdentity identity,
            PositionStore positionStore,
            ProcessedExecutionResultStore processedStore,
            TransactionRunner transactionRunner
    ) {
        this.identity = Objects.requireNonNull(identity, "identity must not be null");
        this.positionStore = Objects.requireNonNull(positionStore, "positionStore must not be null");
        this.processedStore = Objects.requireNonNull(processedStore, "processedStore must not be null");
        this.transactionRunner = Objects.requireNonNull(transactionRunner, "transactionRunner must not be null");
    }

    public synchronized void handle(ExecutionResultOutcome outcome) {
        if (outcome == null) {
            return;
        }
        if (!identity.accountId().equals(outcome.accountId())
                || !identity.strategyId().equals(outcome.strategyId())) {
            return;
        }

        transactionRunner.runInTransaction(() -> {
            if (!processedStore.markIfNew(outcome)) {
                log.atDebug()
                        .addKeyValue("eventId", outcome.eventId())
                        .log("Ignored duplicate execution result");
                return;
            }

            if (outcome.executionStatus() != ExecutionResultStatus.EXECUTED) {
                log.atDebug()
                        .addKeyValue("eventId", outcome.eventId())
                        .addKeyValue("ticker", outcome.instrument())
                        .addKeyValue("status", outcome.executionStatus())
                        .log("Execution not executed; position unchanged");
                return;
            }

            Optional<PositionSnapshot> existing = positionStore.findByInstrument(outcome.instrument());
            if (existing.isPresent()
                    && existing.get().lastSequenceNumber() != null
                    && outcome.sequenceNumber() < existing.get().lastSequenceNumber()) {
                log.atDebug()
                        .addKeyValue("eventId", outcome.eventId())
                        .addKeyValue("ticker", outcome.instrument())
                        .addKeyValue("sequenceNumber", outcome.sequenceNumber())
                        .log("Ignored stale execution result");
                return;
            }

            positionStore.save(new PositionSnapshot(
                    outcome.instrument(),
                    outcome.positionQuantity(),
                    outcome.sequenceNumber()
            ));

            log.atInfo()
                    .addKeyValue("eventId", outcome.eventId())
                    .addKeyValue("ticker", outcome.instrument())
                    .addKeyValue("sequenceNumber", outcome.sequenceNumber())
                    .addKeyValue("positionQuantity", outcome.positionQuantity())
                    .log("Updated portfolio position from execution result");
        });
    }
}
