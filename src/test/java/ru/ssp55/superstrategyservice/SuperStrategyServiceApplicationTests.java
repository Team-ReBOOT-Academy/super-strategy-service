package ru.ssp55.superstrategyservice;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import ru.ssp55.superstrategyservice.health.app.CheckComponentHealthService;
import ru.ssp55.superstrategyservice.health.core.ServiceHealth;
import ru.ssp55.superstrategyservice.health.core.ServiceStatus;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "app.kafka.enabled=false")
class SuperStrategyServiceApplicationTests {

    @Autowired
    private CheckComponentHealthService checkComponentHealthService;

    @Test
    void contextLoadsAndHealthIsUpWithoutDatabase() {
        ServiceHealth health = checkComponentHealthService.checkHealth();

        assertThat(health.status()).isEqualTo(ServiceStatus.UP);
        assertThat(health.service()).isEqualTo("super-strategy-service");
        assertThat(health.version()).isEqualTo("1.0.0");
        assertThat(health.components()).isEmpty();
    }
}
