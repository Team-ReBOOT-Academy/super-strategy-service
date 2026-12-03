package ru.ssp55.superstrategyservice.health.app;

import ru.ssp55.superstrategyservice.health.core.ServiceComponentStatus;

public interface ServiceComponent {
    String getComponentName();
    ServiceComponentStatus getComponentStatus();
}
