package ru.ssp55.superstrategyservice.strategy.adapter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.recommendation.core.HoldTradingStrategy;
import ru.ssp55.superstrategyservice.recommendation.core.TradingStrategy;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.adapter.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.app.TransactionRunner;
import ru.ssp55.superstrategyservice.strategy.app.EmaCrossoverTradingStrategy;
import ru.ssp55.superstrategyservice.strategy.app.PositionStore;
import ru.ssp55.superstrategyservice.strategy.app.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.strategy.app.StrategyStateStore;
import ru.ssp55.superstrategyservice.strategy.app.SwitchableTradingStrategy;
import ru.ssp55.superstrategyservice.strategy.app.UpdatePositionFromResultUseCase;
import ru.ssp55.superstrategyservice.strategy.core.AlternatingTestTradingStrategy;
import ru.ssp55.superstrategyservice.strategy.core.EmaCrossoverEngine;
import ru.ssp55.superstrategyservice.strategy.core.EmaStrategyParameters;
import ru.ssp55.superstrategyservice.strategy.core.StrategyType;

import java.util.Map;

/**
 * Сборка Spring-бинов торговой стратегии с поддержкой переключения без перезапуска сервиса.
 */
@Slf4j
@Configuration
@EnableConfigurationProperties(StrategyProperties.class)
public class StrategyConfig {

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

    @Bean
    @ConditionalOnKafkaEnabled
    public UpdatePositionFromResultUseCase updatePositionFromResultUseCase(
            ServiceIdentity serviceIdentity,
            PositionStore positionStore,
            ProcessedExecutionResultStore processedStore,
            TransactionRunner transactionRunner
    ) {
        return new UpdatePositionFromResultUseCase(
                serviceIdentity,
                positionStore,
                processedStore,
                transactionRunner
        );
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
