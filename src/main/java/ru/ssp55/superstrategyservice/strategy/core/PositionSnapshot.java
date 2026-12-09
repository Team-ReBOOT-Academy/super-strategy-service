package ru.ssp55.superstrategyservice.strategy.core;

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
}
