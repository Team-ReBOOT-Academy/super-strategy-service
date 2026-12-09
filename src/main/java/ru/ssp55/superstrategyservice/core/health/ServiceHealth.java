package ru.ssp55.superstrategyservice.core.health;

import java.util.Map;

public record ServiceHealth(
        ServiceStatus status,
        String service,
        String version,
        Map<String, ServiceComponentHealth> components
) {
}
