package ru.ssp55.superstrategyservice.registration.domain.model;

/**
 * Доменное событие результата регистрации от платформы (без секретного ключа).
 */
public record RegistrationOutcome(
        String eventId,
        String correlationId,
        String causationId,
        String accountId,
        String groupId,
        String strategyId,
        String serviceName,
        RegistrationResultStatus status,
        String reason
) {
}
