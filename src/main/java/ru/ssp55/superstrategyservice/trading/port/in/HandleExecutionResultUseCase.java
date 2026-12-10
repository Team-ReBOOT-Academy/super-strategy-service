package ru.ssp55.superstrategyservice.trading.port.in;

import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultOutcome;

/**
 * Входящий порт обработки фактического результата исполнения рекомендации.
 */
public interface HandleExecutionResultUseCase {

    void handle(ExecutionResultOutcome outcome);
}
