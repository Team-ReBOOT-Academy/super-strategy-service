package ru.ssp55.superstrategyservice.port.out;

import ru.ssp55.superstrategyservice.core.health.ServiceComponentHealth;

public interface HealthIndicatorPort {
    String getComponentName();

    ServiceComponentHealth checkHealth();
}
