package ru.ssp55.superstrategyservice.trading.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.trading.adapter.in.kafka.MarketCandleMapper;
import ru.ssp55.superstrategyservice.trading.application.HandleExecutionResultService;
import ru.ssp55.superstrategyservice.trading.application.ProcessCandleRecommendationService;
import ru.ssp55.superstrategyservice.trading.application.ReceiveMarketCandleService;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.trading.domain.policy.TradingStrategy;
import ru.ssp55.superstrategyservice.trading.port.in.HandleExecutionResultUseCase;
import ru.ssp55.superstrategyservice.registration.port.in.ManageRegistrationUseCase;
import ru.ssp55.superstrategyservice.trading.port.in.ProcessMarketCandleUseCase;
import ru.ssp55.superstrategyservice.trading.port.in.ReceiveMarketCandleUseCase;
import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;
import ru.ssp55.superstrategyservice.trading.port.out.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.trading.port.out.PublishEligibilityPort;
import ru.ssp55.superstrategyservice.trading.port.out.RecommendationEventPublisher;
import ru.ssp55.superstrategyservice.trading.port.out.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.shared.port.out.TransactionRunner;

import java.time.Clock;
import java.util.List;

/**
 * Сборка Spring-бинов обработки рыночных свечей, публикаций рекомендаций и результатов исполнения в Kafka.
 */
@Configuration
@ConditionalOnKafkaEnabled
public class TradingKafkaConfig {

    @Bean
    public MarketCandleMapper marketCandleMapper() {
        return new MarketCandleMapper();
    }

    @Bean
    public ReceiveMarketCandleUseCase receiveMarketCandleUseCase(
            RuntimeActivityCounters counters,
            List<ProcessMarketCandleUseCase> handlers
    ) {
        return new ReceiveMarketCandleService(counters, handlers);
    }

    @Bean
    public PublishEligibilityPort publishEligibilityPort(ManageRegistrationUseCase manageRegistrationUseCase) {
        return manageRegistrationUseCase::canPublishRecommendations;
    }

    @Bean
    public ProcessMarketCandleUseCase processMarketCandleUseCase(
            TradingStrategy tradingStrategy,
            ServiceIdentity serviceIdentity,
            PublishEligibilityPort publishEligibilityPort,
            RecommendationEventPublisher recommendationEventPublisher,
            RecommendationPersistencePort persistencePort,
            TransactionRunner transactionRunner,
            RuntimeActivityCounters runtimeActivityCounters,
            Clock systemClock
    ) {
        return new ProcessCandleRecommendationService(
                tradingStrategy,
                serviceIdentity,
                publishEligibilityPort,
                recommendationEventPublisher,
                persistencePort,
                transactionRunner,
                runtimeActivityCounters,
                systemClock
        );
    }

    @Bean
    public HandleExecutionResultUseCase handleExecutionResultUseCase(
            ServiceIdentity serviceIdentity,
            PositionStore positionStore,
            ProcessedExecutionResultStore processedStore,
            TransactionRunner transactionRunner
    ) {
        return new HandleExecutionResultService(
                serviceIdentity,
                positionStore,
                processedStore,
                transactionRunner
        );
    }
}
