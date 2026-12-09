package ru.ssp55.superstrategyservice.recommendation.app;

import ru.ssp55.superstrategyservice.recommendation.core.TradeRecommendation;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;

/**
 * Исходящий порт публикации торговой рекомендации во внешний брокер.
 */
public interface RecommendationEventPublisher {

    void publish(TradeRecommendation recommendation, ServiceIdentity identity);
}
