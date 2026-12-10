package ru.ssp55.superstrategyservice.trading.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.trading.application.EmaCrossoverTradingStrategy;
import ru.ssp55.superstrategyservice.trading.application.SwitchableTradingStrategy;
import ru.ssp55.superstrategyservice.trading.domain.policy.AlternatingTestTradingStrategy;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaCrossoverEngine;
import ru.ssp55.superstrategyservice.trading.domain.policy.EmaStrategyParameters;
import ru.ssp55.superstrategyservice.trading.domain.policy.HoldTradingStrategy;
import ru.ssp55.superstrategyservice.trading.domain.model.StrategyType;
import ru.ssp55.superstrategyservice.trading.domain.policy.TradingStrategy;
import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;
import ru.ssp55.superstrategyservice.trading.port.out.StrategyStateStore;

import java.util.Map;

/**
 * Сборка Spring-бинов торговой стратегии с поддержкой переключения без перезапуска сервиса.
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(StrategyProperties.class)
public class TradingConfig {

    @Bean
    public EmaStrategyParameters emaStrategyParameters(StrategyProperties properties) {
        return new EmaStrategyParameters(
                properties.emaFastPeriod() > 0 ? properties.emaFastPeriod() : 9,
                properties.emaSlowPeriod() > 0 ? properties.emaSlowPeriod() : 21,
                properties.defaultLots() > 0 ? properties.defaultLots() : 1,
                properties.confidenceScale() > 0 ? properties.confidenceScale() : 200.0
        );
    }

    @Bean
    public EmaCrossoverEngine emaCrossoverEngine() {
        return new EmaCrossoverEngine();
    }

    @Bean
    public SwitchableTradingStrategy switchableTradingStrategy(
            StrategyProperties properties,
            EmaCrossoverEngine engine,
            StrategyStateStore stateStore,
            PositionStore positionStore,
            EmaStrategyParameters parameters
    ) {
        Map<StrategyType, TradingStrategy> strategies = Map.of(
                StrategyType.EMA_CROSSOVER,
                new EmaCrossoverTradingStrategy(engine, stateStore, positionStore, parameters),
                StrategyType.HOLD,
                new HoldTradingStrategy(),
                StrategyType.ALTERNATING,
                new AlternatingTestTradingStrategy(parameters.defaultLots())
        );

        StrategyType initialType = resolveInitialStrategy(properties.active());
        log.info(
                "Active trading strategy: {} (emaFast={}, emaSlow={}, lots={})",
                initialType,
                parameters.fastPeriod(),
                parameters.slowPeriod(),
                parameters.defaultLots()
        );
        return new SwitchableTradingStrategy(strategies, initialType);
    }

    private static StrategyType resolveInitialStrategy(String raw) {
        if (raw == null || raw.isBlank()) {
            return StrategyType.EMA_CROSSOVER;
        }
        try {
            return StrategyType.fromString(raw);
        } catch (IllegalArgumentException e) {
            log.warn("Unknown ACTIVE_STRATEGY_TYPE='{}'; falling back to EMA_CROSSOVER", raw);
            return StrategyType.EMA_CROSSOVER;
        }
    }
}
