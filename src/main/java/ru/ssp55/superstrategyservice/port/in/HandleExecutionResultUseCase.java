package ru.ssp55.superstrategyservice.port.in;

import ru.ssp55.superstrategyservice.core.trading.ExecutionResultOutcome;

/**
 * Входящий порт обработки фактического результата исполнения рекомендации.
 */
public interface HandleExecutionResultUseCase {

    void handle(ExecutionResultOutcome outcome);
}
