package ru.ssp55.superstrategyservice.trading.port.out;

import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultOutcome;

/**
 * Порт дедупликации событий результата исполнения рекомендаций ({@code strategy.recommendation.result}).
 */
public interface ProcessedExecutionResultStore {

    /**
     * Фиксирует факт получения события по {@code eventId}.
     *
     * @return {@code true}, если событие новое; {@code false}, если оно уже обработано ранее
     */
    boolean markIfNew(ExecutionResultOutcome outcome);
}
