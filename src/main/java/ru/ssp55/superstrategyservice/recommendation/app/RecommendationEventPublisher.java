package ru.ssp55.superstrategyservice.recommendation.app;

import ru.ssp55.superstrategyservice.recommendation.core.TradeRecommendation;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;

import java.util.concurrent.CompletableFuture;

/**
 * Исходящий порт публикации торговой рекомендации во внешний брокер.
 */
public interface RecommendationEventPublisher {

    CompletableFuture<Void> publish(TradeRecommendation recommendation, ServiceIdentity identity);
}
