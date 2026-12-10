package ru.ssp55.superstrategyservice.health.domain.model;

import java.util.Map;

public record ServiceHealth(
        ServiceStatus status,
        String service,
        String version,
        Map<String, ServiceComponentHealth> components
) {
}
