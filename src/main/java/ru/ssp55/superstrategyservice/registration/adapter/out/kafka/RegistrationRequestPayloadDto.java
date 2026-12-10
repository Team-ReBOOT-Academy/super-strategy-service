package ru.ssp55.superstrategyservice.registration.adapter.out.kafka;

/**
 * JSON payload события {@code account.registration.request}.
 */
public record RegistrationRequestPayloadDto(
        String secretKey,
        String accountId,
        String accountName,
        String groupId,
        String strategyId,
        String strategyName,
        String serviceName,
        String description
) {
}
