package ru.ssp55.superstrategyservice.health.port.out;

import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentHealth;

public interface HealthIndicatorPort {
    String getComponentName();

    ServiceComponentHealth checkHealth();
}
