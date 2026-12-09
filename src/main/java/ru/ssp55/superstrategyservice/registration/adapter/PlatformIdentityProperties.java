package ru.ssp55.superstrategyservice.registration.adapter;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Настройки идентификации студента, стратегии и сервиса на платформе Trading Replay.
 */
@ConfigurationProperties(prefix = "app.platform.identity")
public record PlatformIdentityProperties(
        String accountId,
        String accountName,
        String groupId,
        String strategyId,
        String strategyName,
        String serviceName,
        String secretKey,
        String description
) {

    @Override
    public String toString() {
        return "PlatformIdentityProperties["
                + "accountId=" + accountId
                + ", accountName=" + accountName
                + ", groupId=" + groupId
                + ", strategyId=" + strategyId
                + ", strategyName=" + strategyName
                + ", serviceName=" + serviceName
                + ", secretKey=" + (secretKey == null || secretKey.isBlank() ? "<empty>" : "***")
                + ", description=" + description
                + "]";
    }
}
