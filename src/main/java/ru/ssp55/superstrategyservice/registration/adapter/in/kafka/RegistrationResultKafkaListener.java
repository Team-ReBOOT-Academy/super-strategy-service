package ru.ssp55.superstrategyservice.registration.adapter.in.kafka;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.common.TopicPartition;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.listener.ConsumerSeekAware;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.EventEnvelope;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.KafkaTopicProperties;
import ru.ssp55.superstrategyservice.registration.adapter.common.RegistrationListenerReadiness;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationOutcome;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationResultStatus;
import ru.ssp55.superstrategyservice.registration.port.in.ManageRegistrationUseCase;
import tools.jackson.databind.JavaType;
import tools.jackson.databind.json.JsonMapper;

import java.util.Locale;
import java.util.Map;

/**
 * Слушатель ответов {@code account.registration.result}. Сообщает о готовности подписки при
 * назначении партиций, никогда не логирует сырое тело (оно содержит {@code secretKey}) и
 * всегда подтверждает оффсет после обработки.
 */
@Slf4j
@Component
@ConditionalOnKafkaEnabled
public class RegistrationResultKafkaListener implements ConsumerSeekAware {

    private static final String EXPECTED_EVENT_TYPE = "account.registration.result";

    private final JsonMapper jsonMapper;
    private final JavaType envelopeType;
    private final ManageRegistrationUseCase manageRegistrationUseCase;
    private final RegistrationListenerReadiness listenerReadiness;
    private final KafkaTopicProperties topics;

    public RegistrationResultKafkaListener(
            JsonMapper jsonMapper,
            ManageRegistrationUseCase manageRegistrationUseCase,
            RegistrationListenerReadiness listenerReadiness,
            KafkaTopicProperties topics
    ) {
        this.jsonMapper = jsonMapper;
        this.envelopeType = jsonMapper.getTypeFactory()
                .constructParametricType(EventEnvelope.class, RegistrationResultPayloadDto.class);
        this.manageRegistrationUseCase = manageRegistrationUseCase;
        this.listenerReadiness = listenerReadiness;
        this.topics = topics;
    }

    @Override
    public void onPartitionsAssigned(
            Map<TopicPartition, Long> assignments,
            ConsumerSeekCallback callback
    ) {
        if (assignments != null && !assignments.isEmpty()) {
            callback.seekToEnd(assignments.keySet());
            listenerReadiness.markReady(topics.registrationResult());
        }
    }

    @KafkaListener(
            id = "registration-result-listener",
            idIsGroup = false,
            groupId = "${app.kafka.group-id}",
            topics = "${app.kafka.topics.registration-result}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void onMessage(String rawMessage, Acknowledgment acknowledgment) {
        try {
            EventEnvelope<RegistrationResultPayloadDto> envelope = jsonMapper.readValue(rawMessage, envelopeType);
            if (envelope == null
                    || !EXPECTED_EVENT_TYPE.equals(envelope.eventType())
                    || envelope.payload() == null
                    || envelope.payload().status() == null) {
                log.warn("Skipped invalid registration result message");
                return;
            }

            RegistrationResultPayloadDto payload = envelope.payload();
            RegistrationResultStatus status = RegistrationResultStatus.valueOf(
                    payload.status().trim().toUpperCase(Locale.ROOT)
            );
            var outcome = new RegistrationOutcome(
                    envelope.eventId(),
                    envelope.correlationId(),
                    envelope.causationId(),
                    payload.accountId(),
                    payload.groupId(),
                    payload.strategyId(),
                    payload.serviceName(),
                    status,
                    payload.reason()
            );
            manageRegistrationUseCase.handleRegistrationOutcome(outcome);
        } catch (Exception e) {
            log.warn("Failed to process registration result message ({})", e.getClass().getSimpleName());
        } finally {
            acknowledgment.acknowledge();
        }
    }
}
