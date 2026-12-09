package ru.ssp55.superstrategyservice.port.in;

import ru.ssp55.superstrategyservice.core.trading.ActiveStrategyStatus;
import ru.ssp55.superstrategyservice.core.trading.StrategyType;

/**
 * Входящий порт просмотра и переключения активной торговой стратегии в рантайме.
 */
public interface ManageActiveStrategyUseCase {

    ActiveStrategyStatus getActiveStrategy();

    ActiveStrategyStatus switchStrategy(StrategyType strategyType);
}
