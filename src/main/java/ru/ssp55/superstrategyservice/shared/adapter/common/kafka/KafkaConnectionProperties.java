package ru.ssp55.superstrategyservice.shared.adapter.common.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Настройки подключения к брокеру Kafka. Секретные поля маскируются в {@link #toString()}.
 */
@ConfigurationProperties(prefix = "app.kafka")
public record KafkaConnectionProperties(
        boolean enabled,
        String bootstrapServers,
        String securityProtocol,
        String saslMechanism,
        String username,
        String password,
        String groupId,
        String autoOffsetReset
) {

    @Override
    public String toString() {
        return "KafkaConnectionProperties["
                + "enabled=" + enabled
                + ", bootstrapServers=" + bootstrapServers
                + ", securityProtocol=" + securityProtocol
                + ", saslMechanism=" + saslMechanism
                + ", username=" + mask(username)
                + ", password=" + mask(password)
                + ", groupId=" + groupId
                + ", autoOffsetReset=" + autoOffsetReset
                + "]";
    }

    private static String mask(String value) {
        return (value == null || value.isBlank()) ? "<empty>" : "***";
    }
}
