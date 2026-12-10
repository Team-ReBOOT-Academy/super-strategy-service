package ru.ssp55.superstrategyservice.health.application;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentStatus;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceStatus;
import ru.ssp55.superstrategyservice.health.port.in.CheckHealthUseCase;
import ru.ssp55.superstrategyservice.health.port.out.HealthIndicatorPort;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Проверяет состояние всех зарегистрированных компонентов сервиса и агрегирует общий статус.
 */
@Slf4j
public class CheckComponentHealthService implements CheckHealthUseCase {

    private final List<HealthIndicatorPort> components;
    private final String serviceName;
    private final String serviceVersion;

    public CheckComponentHealthService(
            List<HealthIndicatorPort> components,
            String serviceName,
            String serviceVersion
    ) {
        this.components = components == null ? List.of() : List.copyOf(components);
        this.serviceName = serviceName == null || serviceName.isBlank() ? "super-strategy-service" : serviceName;
        this.serviceVersion = serviceVersion == null || serviceVersion.isBlank() ? "1.0.0" : serviceVersion;
    }

    @Override
    public ServiceHealth checkHealth() {
        Map<String, ServiceComponentHealth> results = new LinkedHashMap<>();

        List<HealthIndicatorPort> sortedComponents = components.stream()
                .sorted(Comparator.comparing(HealthIndicatorPort::getComponentName, Comparator.nullsLast(String::compareTo)))
                .toList();

        for (HealthIndicatorPort component : sortedComponents) {
            String componentName = component.getComponentName() != null ? component.getComponentName() : "unknown";
            results.put(componentName, evaluateComponent(componentName, component));
        }

        ServiceStatus overallStatus = results.values().stream()
                .allMatch(health -> health.status() == ServiceComponentStatus.UP)
                ? ServiceStatus.UP
                : ServiceStatus.DEGRADED;

        return new ServiceHealth(
                overallStatus,
                serviceName,
                serviceVersion,
                Collections.unmodifiableMap(results)
        );
    }

    private ServiceComponentHealth evaluateComponent(String componentName, HealthIndicatorPort component) {
        try {
            ServiceComponentHealth health = component.checkHealth();
            if (health == null || health.status() == null) {
                return ServiceComponentHealth.unknown("status unavailable");
            }
            return health;
        } catch (Exception e) {
            log.warn("Health check failed for component '{}' ({})", componentName, e.getClass().getSimpleName());
            return ServiceComponentHealth.down("health check failed");
        }
    }
}
