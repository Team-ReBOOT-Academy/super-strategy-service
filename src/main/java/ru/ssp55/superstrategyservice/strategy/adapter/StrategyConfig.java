package ru.ssp55.superstrategyservice.strategy.adapter;

import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.recommendation.core.HoldTradingStrategy;
import ru.ssp55.superstrategyservice.recommendation.core.TradingStrategy;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.adapter.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.strategy.app.EmaCrossoverTradingStrategy;
import ru.ssp55.superstrategyservice.strategy.app.PositionStore;
import ru.ssp55.superstrategyservice.strategy.app.StrategyStateStore;
import ru.ssp55.superstrategyservice.strategy.app.UpdatePositionFromResultUseCase;
import ru.ssp55.superstrategyservice.strategy.core.EmaCrossoverEngine;
import ru.ssp55.superstrategyservice.strategy.core.EmaStrategyParameters;

/**
 * Сборка Spring-бинов торговой стратегии и сменяемых хранилищ состояния.
 */
@Slf4j
@Configuration
@ConditionalOnKafkaEnabled
@EnableConfigurationProperties(StrategyProperties.class)
public class StrategyConfig {

    @Bean
    @ConditionalOnMissingBean(StrategyStateStore.class)
    public StrategyStateStore inMemoryStrategyStateStore() {
        return new InMemoryStrategyStateStore();
    }

    @Bean
    @ConditionalOnMissingBean(PositionStore.class)
    public PositionStore inMemoryPositionStore() {
        return new InMemoryPositionStore();
    }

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
    public TradingStrategy tradingStrategy(
            StrategyProperties properties,
            EmaCrossoverEngine engine,
            StrategyStateStore stateStore,
            PositionStore positionStore,
            EmaStrategyParameters parameters
    ) {
        if ("HOLD".equalsIgnoreCase(properties.active())) {
            log.info("Active trading strategy: HOLD");
            return new HoldTradingStrategy();
        }
        log.info(
                "Active trading strategy: EMA_CROSSOVER (fast={}, slow={}, lots={})",
                parameters.fastPeriod(),
                parameters.slowPeriod(),
                parameters.defaultLots()
        );
        return new EmaCrossoverTradingStrategy(engine, stateStore, positionStore, parameters);
    }

    @Bean
    public UpdatePositionFromResultUseCase updatePositionFromResultUseCase(
            ServiceIdentity serviceIdentity,
            PositionStore positionStore
    ) {
        return new UpdatePositionFromResultUseCase(serviceIdentity, positionStore);
    }
}
