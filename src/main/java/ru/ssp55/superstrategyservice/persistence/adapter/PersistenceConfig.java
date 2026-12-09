package ru.ssp55.superstrategyservice.persistence.adapter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import ru.ssp55.superstrategyservice.recommendation.app.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.shared.app.TransactionRunner;
import ru.ssp55.superstrategyservice.shared.core.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.strategy.app.PositionStore;
import ru.ssp55.superstrategyservice.strategy.app.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.strategy.app.RestoreStrategyStateUseCase;
import ru.ssp55.superstrategyservice.strategy.app.StrategyStateStore;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;

/**
 * Конфигурация долговременного хранения состояния в PostgreSQL через Spring Data JPA.
 */
@Configuration
public class PersistenceConfig {

    @Bean
    public TransactionRunner transactionRunner(PlatformTransactionManager transactionManager) {
        return new SpringTransactionRunner(transactionManager);
    }

    @Bean
    public StrategyStateStore strategyStateStore(
            SpringDataStrategyStreamStateRepository repository,
            JsonMapper jsonMapper,
            Clock systemClock
    ) {
        return new JpaStrategyStateStore(repository, jsonMapper, systemClock);
    }

    @Bean
    public PositionStore positionStore(
            SpringDataPortfolioPositionRepository repository,
            Clock systemClock
    ) {
        return new JpaPositionStore(repository, systemClock);
    }

    @Bean
    public RecommendationPersistencePort recommendationPersistencePort(
            SpringDataMarketCandleRepository candleRepository,
            SpringDataTradeRecommendationRepository recommendationRepository,
            JsonMapper jsonMapper,
            Clock systemClock
    ) {
        return new JpaRecommendationPersistenceAdapter(
                candleRepository,
                recommendationRepository,
                jsonMapper,
                systemClock
        );
    }

    @Bean
    public ProcessedExecutionResultStore processedExecutionResultStore(
            SpringDataProcessedExecutionResultRepository repository,
            Clock systemClock
    ) {
        return new JpaProcessedExecutionResultStore(repository, systemClock);
    }

    @Bean
    public RestoreStrategyStateUseCase restoreStrategyStateUseCase(
            StrategyStateStore strategyStateStore,
            PositionStore positionStore,
            RecommendationPersistencePort recommendationPersistencePort,
            RuntimeActivityCounters runtimeActivityCounters
    ) {
        return new RestoreStrategyStateUseCase(
                strategyStateStore,
                positionStore,
                recommendationPersistencePort,
                runtimeActivityCounters
        );
    }
}
