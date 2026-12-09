package ru.ssp55.superstrategyservice.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.adapter.in.kafka.MarketCandleMapper;
import ru.ssp55.superstrategyservice.application.trading.HandleExecutionResultService;
import ru.ssp55.superstrategyservice.application.trading.ProcessCandleRecommendationService;
import ru.ssp55.superstrategyservice.application.trading.ReceiveMarketCandleService;
import ru.ssp55.superstrategyservice.core.registration.ServiceIdentity;
import ru.ssp55.superstrategyservice.core.shared.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.core.trading.TradingStrategy;
import ru.ssp55.superstrategyservice.port.in.HandleExecutionResultUseCase;
import ru.ssp55.superstrategyservice.port.in.ManageRegistrationUseCase;
import ru.ssp55.superstrategyservice.port.in.ProcessMarketCandleUseCase;
import ru.ssp55.superstrategyservice.port.in.ReceiveMarketCandleUseCase;
import ru.ssp55.superstrategyservice.port.out.PositionStore;
import ru.ssp55.superstrategyservice.port.out.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.port.out.PublishEligibilityPort;
import ru.ssp55.superstrategyservice.port.out.RecommendationEventPublisher;
import ru.ssp55.superstrategyservice.port.out.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.port.out.TransactionRunner;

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
