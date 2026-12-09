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

import java.util.concurrent.TimeUnit;

/**
 * Адаптер публикации торговых рекомендаций в топик {@code strategy.recommendation.created}.
 */
@Component
@ConditionalOnKafkaEnabled
public class KafkaRecommendationPublisher implements RecommendationEventPublisher {

    private static final String EVENT_TYPE = "strategy.recommendation.created";
    private static final long SEND_TIMEOUT_SECONDS = 5L;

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
    public void publish(TradeRecommendation recommendation, ServiceIdentity identity) {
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
        try {
            kafkaTemplate.send(topics.recommendationCreated(), recommendation.instrument(), json)
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while sending recommendation", e);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to publish recommendation to Kafka", e);
        }
    }
}
