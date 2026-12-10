package ru.ssp55.superstrategyservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentStatus;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceHealth;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceStatus;
import ru.ssp55.superstrategyservice.health.port.in.CheckHealthUseCase;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.kafka.enabled=false")
@Testcontainers(disabledWithoutDocker = true)
class SuperStrategyServiceApplicationTests {

    @Container
    @ServiceConnection
    static PostgreSQLContainer postgres = new PostgreSQLContainer("postgres:16-alpine");

    @Autowired
    private CheckHealthUseCase checkHealthUseCase;

    @Test
    void contextLoadsAndHealthReportsDatabaseUp() {
        ServiceHealth health = checkHealthUseCase.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.UP);
        assertThat(health.service()).isEqualTo("super-strategy-service");
        assertThat(health.version()).isEqualTo("1.0.0");
        assertThat(health.components()).containsKey("database");
        assertThat(health.components().get("database").status()).isEqualTo(ServiceComponentStatus.UP);
    }
}
