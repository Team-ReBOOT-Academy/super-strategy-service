package ru.ssp55.superstrategyservice.recommendation.app;

/**
 * Сигнализирует о повторной доставке входного события свечи с уже сохранённым {@code sourceEventId}.
 */
public class DuplicateCandleEventException extends RuntimeException {

    public DuplicateCandleEventException(String sourceEventId, Throwable cause) {
        super("Duplicate candle event detected for sourceEventId=" + sourceEventId, cause);
    }
}
