package ru.ssp55.superstrategyservice.trading.adapter.in.lifecycle;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.trading.port.in.RestoreStrategyStateUseCase;

/**
 * Запускает восстановление состояния стратегии из PostgreSQL после готовности контекста приложения.
 */
@Component
public class StateRecoveryStartupRunner {

    private final RestoreStrategyStateUseCase restoreStrategyStateUseCase;

    public StateRecoveryStartupRunner(RestoreStrategyStateUseCase restoreStrategyStateUseCase) {
        this.restoreStrategyStateUseCase = restoreStrategyStateUseCase;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void onApplicationReady() {
        restoreStrategyStateUseCase.restore();
    }
}
