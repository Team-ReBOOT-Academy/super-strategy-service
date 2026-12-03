package ru.ssp55.superstrategyservice.health.app;

import ru.ssp55.superstrategyservice.health.core.ServiceComponentHealth;

public interface ServiceComponent {
    String getComponentName();

    ServiceComponentHealth checkHealth();
}
