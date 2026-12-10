package ru.ssp55.superstrategyservice.registration.adapter.out.kafka;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.registration.port.out.HeartbeatEventPublisher;
import ru.ssp55.superstrategyservice.registration.domain.model.HeartbeatSnapshot;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.KafkaTopicProperties;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.EventEnvelope;
import tools.jackson.databind.json.JsonMapper;

import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Адаптер публикации {@code account.service.heartbeat} в Kafka.
 */
@Component
@ConditionalOnKafkaEnabled
public class KafkaHeartbeatPublisher implements HeartbeatEventPublisher {

    private static final long SEND_TIMEOUT_SECONDS = 5L;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final KafkaTopicProperties topics;

    public KafkaHeartbeatPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            JsonMapper jsonMapper,
            KafkaTopicProperties topics
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.topics = topics;
    }

    @Override
    public void publishHeartbeat(HeartbeatSnapshot snapshot) {
        ServiceIdentity id = snapshot.identity();
        var payload = new HeartbeatPayloadDto(
                id.secretKey(),
                id.accountId(),
                id.groupId(),
                id.strategyId(),
                id.serviceName(),
                snapshot.instanceId(),
                snapshot.status(),
                snapshot.startedAt(),
                snapshot.sentAt(),
                snapshot.processedCandles(),
                snapshot.publishedRecommendations(),
                snapshot.lastProcessedSequenceNumber(),
                snapshot.metadata()
        );
        EventEnvelope<HeartbeatPayloadDto> envelope = EventEnvelope.of(
                UUID.randomUUID().toString(),
                "account.service.heartbeat",
                snapshot.sentAt(),
                "hb-" + snapshot.instanceId(),
                null,
                id.serviceName(),
                payload
        );

        String json = jsonMapper.writeValueAsString(envelope);
        try {
            kafkaTemplate.send(topics.heartbeat(), id.accountId(), json)
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while sending heartbeat", e);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to publish heartbeat to Kafka", e);
        }
    }
}
