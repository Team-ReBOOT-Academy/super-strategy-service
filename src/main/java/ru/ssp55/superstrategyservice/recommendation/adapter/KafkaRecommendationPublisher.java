package ru.ssp55.superstrategyservice.recommendation.adapter;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.recommendation.app.RecommendationEventPublisher;
import ru.ssp55.superstrategyservice.recommendation.core.TradeRecommendation;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.adapter.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.adapter.kafka.KafkaTopicProperties;
import ru.ssp55.superstrategyservice.shared.core.EventEnvelope;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.CompletableFuture;

/**
 * Адаптер публикации торговых рекомендаций в топик {@code strategy.recommendation.created}.
 */
@Component
@ConditionalOnKafkaEnabled
public class KafkaRecommendationPublisher implements RecommendationEventPublisher {

    private static final String EVENT_TYPE = "strategy.recommendation.created";

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final KafkaTopicProperties topics;

    public KafkaRecommendationPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            JsonMapper jsonMapper,
            KafkaTopicProperties topics
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.topics = topics;
    }

    @Override
    public CompletableFuture<Void> publish(TradeRecommendation recommendation, ServiceIdentity identity) {
        var payload = new RecommendationCreatedPayloadDto(
                recommendation.recommendationId(),
                recommendation.sourceEventId(),
                recommendation.runId(),
                identity.secretKey(),
                identity.strategyId(),
                identity.accountId(),
                identity.groupId(),
                recommendation.instrument(),
                recommendation.sequenceNumber(),
                recommendation.signal().name(),
                recommendation.confidence(),
                recommendation.suggestedQuantity(),
                recommendation.dataQuality().name(),
                recommendation.reason(),
                recommendation.processingTimeMs(),
                recommendation.metadata()
        );
        EventEnvelope<RecommendationCreatedPayloadDto> envelope = EventEnvelope.of(
                recommendation.eventId(),
                EVENT_TYPE,
                recommendation.occurredAt(),
                recommendation.correlationId(),
                recommendation.causationId(),
                identity.serviceName(),
                payload
        );

        String json = jsonMapper.writeValueAsString(envelope);
        return kafkaTemplate.send(topics.recommendationCreated(), recommendation.instrument(), json)
                .thenAccept(result -> {});
    }
}
