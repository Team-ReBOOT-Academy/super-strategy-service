package ru.ssp55.superstrategyservice.recommendation.adapter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.recommendation.app.ProcessCandleRecommendationUseCase;
import ru.ssp55.superstrategyservice.recommendation.app.PublishEligibilityPort;
import ru.ssp55.superstrategyservice.recommendation.app.RecommendationEventPublisher;
import ru.ssp55.superstrategyservice.recommendation.app.RecommendationPersistencePort;
import ru.ssp55.superstrategyservice.recommendation.core.TradingStrategy;
import ru.ssp55.superstrategyservice.registration.app.ManageRegistrationUseCase;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.adapter.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.app.TransactionRunner;
import ru.ssp55.superstrategyservice.shared.core.RuntimeActivityCounters;

import java.time.Clock;

/**
 * Сборка Spring-бинов контекста формирования и публикации торговых рекомендаций.
 */
@Configuration
@ConditionalOnKafkaEnabled
public class RecommendationConfig {

    @Bean
    public PublishEligibilityPort publishEligibilityPort(ManageRegistrationUseCase manageRegistrationUseCase) {
        return manageRegistrationUseCase::canPublishRecommendations;
    }

    @Bean
    public ProcessCandleRecommendationUseCase processCandleRecommendationUseCase(
            TradingStrategy tradingStrategy,
            ServiceIdentity serviceIdentity,
            PublishEligibilityPort publishEligibilityPort,
            RecommendationEventPublisher recommendationEventPublisher,
            RecommendationPersistencePort persistencePort,
            TransactionRunner transactionRunner,
            RuntimeActivityCounters runtimeActivityCounters,
            Clock systemClock
    ) {
        return new ProcessCandleRecommendationUseCase(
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
}
