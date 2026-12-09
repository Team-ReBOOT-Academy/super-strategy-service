package ru.ssp55.superstrategyservice.application.trading;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.core.registration.ServiceIdentity;
import ru.ssp55.superstrategyservice.core.trading.ExecutionResultOutcome;
import ru.ssp55.superstrategyservice.core.trading.ExecutionResultStatus;
import ru.ssp55.superstrategyservice.core.trading.PositionSnapshot;
import ru.ssp55.superstrategyservice.port.in.HandleExecutionResultUseCase;
import ru.ssp55.superstrategyservice.port.out.PositionStore;
import ru.ssp55.superstrategyservice.port.out.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.port.out.TransactionRunner;

import java.util.Objects;
import java.util.Optional;

/**
 * Обновляет известную сервису позицию по инструменту строго по фактическим
 * результатам исполнения ({@code EXECUTED}), отбрасывая чужие, дублирующиеся и устаревшие события.
 */
@Slf4j
public class HandleExecutionResultService implements HandleExecutionResultUseCase {

    private final ServiceIdentity identity;
    private final PositionStore positionStore;
    private final ProcessedExecutionResultStore processedStore;
    private final TransactionRunner transactionRunner;

    public HandleExecutionResultService(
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

    @Override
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
