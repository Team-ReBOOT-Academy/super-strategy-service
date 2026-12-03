package ru.ssp55.superstrategyservice.health.core;

import com.fasterxml.jackson.annotation.JsonInclude;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ServiceComponentHealth(
        ServiceComponentStatus status,
        String details
) {
    public static ServiceComponentHealth up() {
        return new ServiceComponentHealth(ServiceComponentStatus.UP, null);
    }

    public static ServiceComponentHealth up(String details) {
        return new ServiceComponentHealth(ServiceComponentStatus.UP, details);
    }

    public static ServiceComponentHealth down(String details) {
        return new ServiceComponentHealth(ServiceComponentStatus.DOWN, details);
    }

    public static ServiceComponentHealth unknown(String details) {
        return new ServiceComponentHealth(ServiceComponentStatus.UNKNOWN, details);
    }
}
