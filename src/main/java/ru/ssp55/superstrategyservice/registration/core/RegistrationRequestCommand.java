package ru.ssp55.superstrategyservice.registration.core;

import java.time.Instant;
import java.util.Objects;

/**
 * Команда публикации запроса регистрации с идентификаторами конкретной попытки.
 */
public record RegistrationRequestCommand(
        String eventId,
        String correlationId,
        Instant occurredAt,
        ServiceIdentity identity
) {

    public RegistrationRequestCommand {
        Objects.requireNonNull(eventId, "eventId must not be null");
        Objects.requireNonNull(correlationId, "correlationId must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");
        Objects.requireNonNull(identity, "identity must not be null");
    }
}
