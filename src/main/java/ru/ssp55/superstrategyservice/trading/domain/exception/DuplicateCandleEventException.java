package ru.ssp55.superstrategyservice.trading.domain.exception;

/**
 * Сигнализирует о повторной доставке входного события свечи с уже сохранённым {@code sourceEventId}.
 */
public class DuplicateCandleEventException extends RuntimeException {

    public DuplicateCandleEventException(String sourceEventId, Throwable cause) {
        super("Duplicate candle event detected for sourceEventId=" + sourceEventId, cause);
    }
}
