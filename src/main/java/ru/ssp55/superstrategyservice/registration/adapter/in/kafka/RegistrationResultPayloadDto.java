package ru.ssp55.superstrategyservice.registration.adapter.in.kafka;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * JSON payload события {@code account.registration.result}. Поле {@code secretKey} намеренно игнорируется.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record RegistrationResultPayloadDto(
        String accountId,
        String groupId,
        String strategyId,
        String serviceName,
        String status,
        String reason
) {
}
