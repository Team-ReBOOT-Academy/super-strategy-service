package ru.ssp55.superstrategyservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.ssp55.superstrategyservice.health.app.CheckComponentHealthService;
import ru.ssp55.superstrategyservice.health.core.ServiceComponentStatus;
import ru.ssp55.superstrategyservice.health.core.ServiceHealth;
import ru.ssp55.superstrategyservice.health.core.ServiceStatus;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class SuperStrategyServiceApplicationTests {

    @Autowired
    private CheckComponentHealthService checkComponentHealthService;

    @Test
    void contextLoadsAndDatabaseHealthIsUp() {
        ServiceHealth health = checkComponentHealthService.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.UP);
        assertThat(health.service()).isEqualTo("super-strategy-service");
        assertThat(health.version()).isEqualTo("1.0.0");
        assertThat(health.components()).containsKey("database");
        assertThat(health.components().get("database").status()).isEqualTo(ServiceComponentStatus.UP);
        assertThat(health.components().get("database").details()).isNull();
    }
}
