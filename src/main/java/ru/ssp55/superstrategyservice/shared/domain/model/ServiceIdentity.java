package ru.ssp55.superstrategyservice.shared.domain.model;

/**
 * Value Object со стабильной идентификацией студента, стратегии и сервиса на платформе.
 */
public record ServiceIdentity(
        String accountId,
        String accountName,
        String groupId,
        String strategyId,
        String strategyName,
        String serviceName,
        String secretKey,
        String description
) {

    public ServiceIdentity {
        accountId = requireNonBlank(accountId, "accountId");
        accountName = requireNonBlank(accountName, "accountName");
        groupId = requireNonBlank(groupId, "groupId");
        strategyId = requireNonBlank(strategyId, "strategyId");
        strategyName = requireNonBlank(strategyName, "strategyName");
        serviceName = requireNonBlank(serviceName, "serviceName");
        secretKey = requireNonBlank(secretKey, "secretKey");
        description = description == null ? "" : description.trim();
    }

    private static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(fieldName + " must not be blank");
        }
        return value.trim();
    }

    @Override
    public String toString() {
        return "ServiceIdentity["
                + "accountId=" + accountId
                + ", accountName=" + accountName
                + ", groupId=" + groupId
                + ", strategyId=" + strategyId
                + ", strategyName=" + strategyName
                + ", serviceName=" + serviceName
                + ", secretKey=***"
                + ", description=" + description
                + "]";
    }
}
