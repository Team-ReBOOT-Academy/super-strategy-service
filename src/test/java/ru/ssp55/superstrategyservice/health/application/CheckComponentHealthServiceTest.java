package ru.ssp55.superstrategyservice.health.application;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentStatus;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceStatus;
import ru.ssp55.superstrategyservice.health.port.out.HealthIndicatorPort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CheckComponentHealthServiceTest {

    private static final String SERVICE_NAME = "super-strategy-service";
    private static final String SERVICE_VERSION = "1.0.0";

    @Test
    void returnsUpWithEmptyComponentsWhenNoComponentsRegistered() {
        var service = new CheckComponentHealthService(List.of(), SERVICE_NAME, SERVICE_VERSION);

        ServiceHealth health = service.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.UP);
        assertThat(health.service()).isEqualTo(SERVICE_NAME);
        assertThat(health.version()).isEqualTo(SERVICE_VERSION);
        assertThat(health.components()).isEmpty();
    }

    @Test
    void returnsUpWhenAllComponentsAreUp() {
        var service = new CheckComponentHealthService(
                List.of(
                        component("database", ServiceComponentHealth::up),
                        component("broker", () -> ServiceComponentHealth.up("connected"))
                ),
                SERVICE_NAME,
                SERVICE_VERSION
        );

        ServiceHealth health = service.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.UP);
        assertThat(health.components()).containsOnlyKeys("broker", "database");
        assertThat(health.components().get("database").status()).isEqualTo(ServiceComponentStatus.UP);
        assertThat(health.components().get("broker").status()).isEqualTo(ServiceComponentStatus.UP);
    }

    @Test
    void returnsDegradedWhenAnyComponentIsDown() {
        var service = new CheckComponentHealthService(
                List.of(
                        component("database", () -> ServiceComponentHealth.down("connection unavailable")),
                        component("broker", ServiceComponentHealth::up)
                ),
                SERVICE_NAME,
                SERVICE_VERSION
        );

        ServiceHealth health = service.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.DEGRADED);
        assertThat(health.components().get("database"))
                .isEqualTo(ServiceComponentHealth.down("connection unavailable"));
    }

    @Test
    void returnsDegradedWhenAnyComponentIsUnknownOrNull() {
        var service = new CheckComponentHealthService(
                List.of(
                        component("cache", () -> ServiceComponentHealth.unknown("not initialized")),
                        component("feed", () -> null)
                ),
                SERVICE_NAME,
                SERVICE_VERSION
        );

        ServiceHealth health = service.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.DEGRADED);
        assertThat(health.components().get("cache").status()).isEqualTo(ServiceComponentStatus.UNKNOWN);
        assertThat(health.components().get("feed"))
                .isEqualTo(ServiceComponentHealth.unknown("status unavailable"));
    }

    @Test
    void returnsDegradedAndDoesNotLeakExceptionMessageWhenComponentThrows() {
        var service = new CheckComponentHealthService(
                List.of(component("database", () -> {
                    throw new IllegalStateException("jdbc:postgresql://localhost:5433/super_strategy password=super-secret");
                })),
                SERVICE_NAME,
                SERVICE_VERSION
        );

        ServiceHealth health = service.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.DEGRADED);
        ServiceComponentHealth dbHealth = health.components().get("database");
        assertThat(dbHealth.status()).isEqualTo(ServiceComponentStatus.DOWN);
        assertThat(dbHealth.details()).isEqualTo("health check failed");
        assertThat(dbHealth.details()).doesNotContain("super-secret", "password");
    }

    private HealthIndicatorPort component(String name, java.util.function.Supplier<ServiceComponentHealth> supplier) {
        return new HealthIndicatorPort() {
            @Override
            public String getComponentName() {
                return name;
            }

            @Override
            public ServiceComponentHealth checkHealth() {
                return supplier.get();
            }
        };
    }
}
