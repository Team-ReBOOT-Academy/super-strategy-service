package ru.ssp55.superstrategyservice.trading.port.in;

import ru.ssp55.superstrategyservice.trading.domain.model.ActiveStrategyStatus;
import ru.ssp55.superstrategyservice.trading.domain.model.StrategyType;

/**
 * Входящий порт просмотра и переключения активной торговой стратегии в рантайме.
 */
public interface ManageActiveStrategyUseCase {

    ActiveStrategyStatus getActiveStrategy();

    ActiveStrategyStatus switchStrategy(StrategyType strategyType);
}
