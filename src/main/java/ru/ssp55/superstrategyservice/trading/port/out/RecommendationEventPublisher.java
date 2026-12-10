package ru.ssp55.superstrategyservice.trading.port.out;

import ru.ssp55.superstrategyservice.trading.domain.model.TradeRecommendation;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;

import java.util.concurrent.CompletableFuture;

/**
 * Исходящий порт публикации торговой рекомендации во внешний брокер.
 */
public interface RecommendationEventPublisher {

    CompletableFuture<Void> publish(TradeRecommendation recommendation, ServiceIdentity identity);
}
