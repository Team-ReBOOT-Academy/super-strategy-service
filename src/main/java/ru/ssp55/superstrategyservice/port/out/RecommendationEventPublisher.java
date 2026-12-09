package ru.ssp55.superstrategyservice.port.out;

import ru.ssp55.superstrategyservice.core.trading.TradeRecommendation;
import ru.ssp55.superstrategyservice.core.registration.ServiceIdentity;

import java.util.concurrent.CompletableFuture;

/**
 * Исходящий порт публикации торговой рекомендации во внешний брокер.
 */
public interface RecommendationEventPublisher {

    CompletableFuture<Void> publish(TradeRecommendation recommendation, ServiceIdentity identity);
}
