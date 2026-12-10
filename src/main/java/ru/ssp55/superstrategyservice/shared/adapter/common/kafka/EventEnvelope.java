package ru.ssp55.superstrategyservice.shared.adapter.common.kafka;

import java.time.Instant;
import java.util.Objects;

/**
 * Общая JSON-обёртка событий платформы Trading Replay (глава 5 документации платформы).
 */
public record EventEnvelope<T>(
        String eventId,
        String eventType,
        String schemaVersion,
        Instant occurredAt,
        String correlationId,
        String causationId,
        String producer,
        T payload
) {

    public static final String SCHEMA_VERSION_1_0 = "1.0";

    public static <T> EventEnvelope<T> of(
            String eventId,
            String eventType,
            Instant occurredAt,
            String correlationId,
            String causationId,
            String producer,
            T payload
    ) {
        return new EventEnvelope<>(
                Objects.requireNonNull(eventId, "eventId must not be null"),
                Objects.requireNonNull(eventType, "eventType must not be null"),
                SCHEMA_VERSION_1_0,
                Objects.requireNonNull(occurredAt, "occurredAt must not be null"),
                correlationId,
                causationId,
                Objects.requireNonNull(producer, "producer must not be null"),
                Objects.requireNonNull(payload, "payload must not be null")
        );
    }
}
