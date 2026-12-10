package ru.ssp55.superstrategyservice.health.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.ApplicationContext;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.ssp55.superstrategyservice.health.port.out.HealthIndicatorPort;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = {
        "app.kafka.enabled=true",
        "app.kafka.bootstrap-servers=127.0.0.1:19092",
        "app.kafka.security-protocol=PLAINTEXT",
        "app.health.kafka.validation-timeout-ms=500",
        "app.platform.identity.account-id=test-account",
        "app.platform.identity.secret-key=test-key",
        "spring.kafka.listener.auto-startup=false"
})
@Testcontainers(disabledWithoutDocker = true)
class KafkaHealthWiringTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private ApplicationContext applicationContext;

    @Test
    void registersKafkaHealthComponentWhenKafkaIsConfigured() {
        Map<String, HealthIndicatorPort> components = applicationContext.getBeansOfType(HealthIndicatorPort.class);

        assertThat(components.values())
                .extracting(HealthIndicatorPort::getComponentName)
                .containsExactlyInAnyOrder("database", "messageBroker");
    }
}
