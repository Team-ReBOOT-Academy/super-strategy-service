package ru.ssp55.superstrategyservice.registration.adapter.in.kafka;

import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.ConsumerSeekAware;
import org.springframework.kafka.support.Acknowledgment;
import ru.ssp55.superstrategyservice.registration.adapter.common.RegistrationListenerReadiness;
import ru.ssp55.superstrategyservice.registration.adapter.out.kafka.KafkaHeartbeatPublisher;
import ru.ssp55.superstrategyservice.registration.adapter.out.kafka.KafkaRegistrationPublisher;
import ru.ssp55.superstrategyservice.registration.application.ManageRegistrationService;
import ru.ssp55.superstrategyservice.registration.domain.model.HeartbeatSnapshot;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationRequestCommand;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationSession;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationStatus;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.KafkaTopicProperties;
import ru.ssp55.superstrategyservice.registration.port.out.RegistrationEventPublisher;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RegistrationKafkaAdapterTest {

    private static final JsonMapper JSON_MAPPER = JsonMapper.builder().build();
    private static final KafkaTopicProperties TOPICS = new KafkaTopicProperties(
            "account.registration.request",
            "account.registration.result",
            "account.service.heartbeat",
            "market.candle.default",
            "strategy.recommendation.created",
            "strategy.recommendation.result"
    );

    private static ServiceIdentity identity() {
        return new ServiceIdentity(
                "plotskiy-ra",
                "Плоцкий Роман",
                "МПБ-401",
                "super-strategy-service",
                "Multi-Strategy Service",
                "super-strategy-service",
                "PAIR-KEY-01",
                "Проверка регистрации"
        );
    }

    @Test
    void serializesRegistrationRequestInPlatformEnvelopeFormat() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        var jsonCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        when(kafkaTemplate.send(eq("account.registration.request"), eq("plotskiy-ra"), jsonCaptor.capture()))
                .thenReturn(CompletableFuture.completedFuture(null));

        var adapter = new KafkaRegistrationPublisher(
                kafkaTemplate,
                JSON_MAPPER,
                TOPICS,
                new RegistrationListenerReadiness()
        );
        adapter.publishRegistrationRequest(new RegistrationRequestCommand(
                "req-1",
                "corr-1",
                Instant.parse("2026-12-09T10:00:00Z"),
                identity()
        ));

        JsonNode root = JSON_MAPPER.readTree(jsonCaptor.getValue());
        assertThat(root.get("eventId").asString()).isEqualTo("req-1");
        assertThat(root.get("eventType").asString()).isEqualTo("account.registration.request");
        assertThat(root.get("schemaVersion").asString()).isEqualTo("1.0");
        assertThat(root.get("occurredAt").asString()).isEqualTo("2026-12-09T10:00:00Z");
        assertThat(root.get("correlationId").asString()).isEqualTo("corr-1");
        assertThat(root.get("causationId").isNull()).isTrue();
        assertThat(root.get("producer").asString()).isEqualTo("super-strategy-service");

        JsonNode payload = root.get("payload");
        assertThat(payload.get("secretKey").asString()).isEqualTo("PAIR-KEY-01");
        assertThat(payload.get("accountId").asString()).isEqualTo("plotskiy-ra");
        assertThat(payload.get("groupId").asString()).isEqualTo("МПБ-401");
        assertThat(payload.get("strategyId").asString()).isEqualTo("super-strategy-service");
        assertThat(payload.get("serviceName").asString()).isEqualTo("super-strategy-service");
    }

    @Test
    void serializesHeartbeatInPlatformEnvelopeFormat() {
        @SuppressWarnings("unchecked")
        KafkaTemplate<String, String> kafkaTemplate = mock(KafkaTemplate.class);
        var jsonCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        when(kafkaTemplate.send(eq("account.service.heartbeat"), eq("plotskiy-ra"), jsonCaptor.capture()))
                .thenReturn(CompletableFuture.completedFuture(null));

        var adapter = new KafkaHeartbeatPublisher(kafkaTemplate, JSON_MAPPER, TOPICS);
        adapter.publishHeartbeat(new HeartbeatSnapshot(
                identity(),
                "inst-42",
                "UP",
                Instant.parse("2026-12-09T10:00:00Z"),
                Instant.parse("2026-12-09T10:00:05Z"),
                12L,
                3L,
                51L,
                Map.of("appVersion", "1.0.0")
        ));

        JsonNode root = JSON_MAPPER.readTree(jsonCaptor.getValue());
        assertThat(root.get("eventType").asString()).isEqualTo("account.service.heartbeat");
        assertThat(root.get("schemaVersion").asString()).isEqualTo("1.0");
        assertThat(root.get("producer").asString()).isEqualTo("super-strategy-service");

        JsonNode payload = root.get("payload");
        assertThat(payload.get("secretKey").asString()).isEqualTo("PAIR-KEY-01");
        assertThat(payload.get("instanceId").asString()).isEqualTo("inst-42");
        assertThat(payload.get("status").asString()).isEqualTo("UP");
        assertThat(payload.get("processedCandles").asLong()).isEqualTo(12L);
        assertThat(payload.get("publishedRecommendations").asLong()).isEqualTo(3L);
        assertThat(payload.get("lastProcessedSequenceNumber").asLong()).isEqualTo(51L);
        assertThat(payload.get("metadata").get("appVersion").asString()).isEqualTo("1.0.0");
    }

    @Test
    void listenerParsesRegisteredResultAndAcknowledgesOffset() {
        var session = new RegistrationSession(identity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        session.createAttempt("req-1", "corr-1", Instant.parse("2026-12-09T10:00:00Z"));
        var publisher = mock(RegistrationEventPublisher.class);
        var useCase = new ManageRegistrationService(
                session,
                publisher,
                Clock.fixed(Instant.parse("2026-12-09T10:00:01Z"), ZoneOffset.UTC)
        );
        var listener = new RegistrationResultKafkaListener(
                JSON_MAPPER,
                useCase,
                new RegistrationListenerReadiness(),
                TOPICS
        );
        var ack = mock(Acknowledgment.class);

        String message = """
                {
                  "eventId": "res-1",
                  "eventType": "account.registration.result",
                  "schemaVersion": "1.0",
                  "occurredAt": "2026-12-09T10:00:01Z",
                  "correlationId": "corr-1",
                  "causationId": "req-1",
                  "producer": "trading-platform",
                  "payload": {
                    "secretKey": "PAIR-KEY-01",
                    "accountId": "plotskiy-ra",
                    "groupId": "МПБ-401",
                    "strategyId": "super-strategy-service",
                    "serviceName": "super-strategy-service",
                    "status": "REGISTERED",
                    "reason": "Account service has been registered."
                  }
                }
                """;

        listener.onMessage(message, ack);

        assertThat(useCase.getStatus()).isEqualTo(RegistrationStatus.REGISTERED);
        verify(ack).acknowledge();
    }

    @Test
    void listenerAcknowledgesAndDoesNotThrowOnMalformedMessage() {
        var session = new RegistrationSession(identity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        var publisher = mock(RegistrationEventPublisher.class);
        var useCase = new ManageRegistrationService(
                session,
                publisher,
                Clock.fixed(Instant.parse("2026-12-09T10:00:01Z"), ZoneOffset.UTC)
        );
        var listener = new RegistrationResultKafkaListener(
                JSON_MAPPER,
                useCase,
                new RegistrationListenerReadiness(),
                TOPICS
        );
        var ack = mock(Acknowledgment.class);

        listener.onMessage("{not-valid-json", ack);

        assertThat(useCase.getStatus()).isEqualTo(RegistrationStatus.PENDING);
        verify(ack).acknowledge();
    }

    @Test
    void listenerSeeksToEndAndMarksPublisherReadyOnPartitionAssignment() {
        var session = new RegistrationSession(identity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        var publisher = mock(RegistrationEventPublisher.class);
        var useCase = new ManageRegistrationService(
                session,
                publisher,
                Clock.fixed(Instant.parse("2026-12-09T10:00:01Z"), ZoneOffset.UTC)
        );
        var listenerReadiness = new RegistrationListenerReadiness();
        var listener = new RegistrationResultKafkaListener(JSON_MAPPER, useCase, listenerReadiness, TOPICS);
        var callback = mock(ConsumerSeekAware.ConsumerSeekCallback.class);
        var partition = new TopicPartition("account.registration.result", 0);

        listener.onPartitionsAssigned(Map.of(partition, 163751L), callback);

        verify(callback).seekToEnd(Map.of(partition, 163751L).keySet());
        assertThat(listenerReadiness.isReady()).isTrue();
    }
}
