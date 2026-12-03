package ru.ssp55.superstrategyservice.health.app;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import ru.ssp55.superstrategyservice.health.core.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.health.core.ServiceComponentStatus;
import ru.ssp55.superstrategyservice.health.core.ServiceHealth;
import ru.ssp55.superstrategyservice.health.core.ServiceStatus;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Проверяет состояние всех зарегистрированных компонентов сервиса и агрегирует общий статус.
 */
@Slf4j
@Service
public class CheckComponentHealthService {

    private final List<ServiceComponent> components;
    private final String serviceName;
    private final String serviceVersion;

    public CheckComponentHealthService(
            List<ServiceComponent> components,
            @Value("${spring.application.name:super-strategy-service}") String serviceName,
            @Value("${spring.application.version:1.0.0}") String serviceVersion
    ) {
        this.components = components == null ? List.of() : List.copyOf(components);
        this.serviceName = serviceName;
        this.serviceVersion = serviceVersion;
    }

    public ServiceHealth checkHealth() {
        Map<String, ServiceComponentHealth> results = new LinkedHashMap<>();

        List<ServiceComponent> sortedComponents = components.stream()
                .sorted(Comparator.comparing(ServiceComponent::getComponentName, Comparator.nullsLast(String::compareTo)))
                .toList();

        for (ServiceComponent component : sortedComponents) {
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

    private ServiceComponentHealth evaluateComponent(String componentName, ServiceComponent component) {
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
