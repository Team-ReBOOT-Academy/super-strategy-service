package ru.ssp55.superstrategyservice.trading.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.JpaPositionStore;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.JpaProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.JpaRecommendationPersistenceAdapter;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.JpaStrategyStateStore;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataMarketCandleRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataPortfolioPositionRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataProcessedExecutionResultRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataStrategyStreamStateRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataTradeRecommendationRepository;
import ru.ssp55.superstrategyservice.trading.application.RestoreStrategyStateService;
import ru.ssp55.superstrategyservice.trading.port.in.RestoreStrategyStateUseCase;
import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;
import ru.ssp55.superstrategyservice.trading.port.out.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.trading.port.out.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.trading.port.out.StrategyStateStore;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;

/**
 * Конфигурация долговременного хранения торгового контекста в PostgreSQL через Spring Data JPA.
 */
@Configuration
public class TradingPersistenceConfig {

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
        return new RestoreStrategyStateService(
                strategyStateStore,
                positionStore,
                recommendationPersistencePort,
                runtimeActivityCounters
        );
    }
}
