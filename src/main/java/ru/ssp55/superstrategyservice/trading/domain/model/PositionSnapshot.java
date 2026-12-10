package ru.ssp55.superstrategyservice.trading.domain.model;

import java.util.Objects;

/**
 * Текущая подтверждённая позиция по инструменту (в бумагах), полученная из результатов исполнения.
 */
public record PositionSnapshot(
        String instrument,
        long positionQuantity,
        Long lastSequenceNumber
) {

    public PositionSnapshot {
        if (instrument == null || instrument.isBlank()) {
            throw new IllegalArgumentException("instrument must not be blank");
        }
        instrument = instrument.trim();
    }

    public static PositionSnapshot fromExecution(ExecutionResultOutcome outcome) {
        Objects.requireNonNull(outcome, "outcome must not be null");
        return new PositionSnapshot(
                outcome.instrument(),
                outcome.positionQuantity(),
                outcome.sequenceNumber()
        );
    }

    public boolean isNewerThan(long incomingSequenceNumber) {
        return lastSequenceNumber != null && incomingSequenceNumber < lastSequenceNumber;
    }
}
