package ru.ssp55.superstrategyservice.registration.adapter.out.kafka;

import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.EventEnvelope;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.KafkaTopicProperties;
import ru.ssp55.superstrategyservice.registration.adapter.common.RegistrationListenerReadiness;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationRequestCommand;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.registration.port.out.RegistrationEventPublisher;
import tools.jackson.databind.json.JsonMapper;

import java.util.concurrent.TimeUnit;

/**
 * Адаптер публикации {@code account.registration.request} в Kafka.
 * Отслеживает готовность слушателя результатов, чтобы не потерять ответ платформы.
 */
@Slf4j
@Component
@ConditionalOnKafkaEnabled
public class KafkaRegistrationPublisher implements RegistrationEventPublisher {

    private static final long SEND_TIMEOUT_SECONDS = 5L;

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;
    private final KafkaTopicProperties topics;
    private final RegistrationListenerReadiness listenerReadiness;

    public KafkaRegistrationPublisher(
            KafkaTemplate<String, String> kafkaTemplate,
            JsonMapper jsonMapper,
            KafkaTopicProperties topics,
            RegistrationListenerReadiness listenerReadiness
    ) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
        this.topics = topics;
        this.listenerReadiness = listenerReadiness;
    }

    @Override
    public boolean isResultListenerReady() {
        return listenerReadiness.isReady();
    }

    @Override
    public void publishRegistrationRequest(RegistrationRequestCommand command) {
        ServiceIdentity id = command.identity();
        var payload = new RegistrationRequestPayloadDto(
                id.secretKey(),
                id.accountId(),
                id.accountName(),
                id.groupId(),
                id.strategyId(),
                id.strategyName(),
                id.serviceName(),
                id.description()
        );
        EventEnvelope<RegistrationRequestPayloadDto> envelope = EventEnvelope.of(
                command.eventId(),
                "account.registration.request",
                command.occurredAt(),
                command.correlationId(),
                null,
                id.serviceName(),
                payload
        );

        String json = jsonMapper.writeValueAsString(envelope);
        try {
            kafkaTemplate.send(topics.registrationRequest(), id.accountId(), json)
                    .get(SEND_TIMEOUT_SECONDS, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted while sending registration request", e);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to publish registration request to Kafka", e);
        }
    }
}
