package ru.ssp55.superstrategyservice.health.adapter.out.kafka;

import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.admin.AdminClient;
import org.apache.kafka.clients.admin.DescribeClusterOptions;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaAdmin;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.health.port.out.HealthIndicatorPort;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentHealth;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;

import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

/**
 * Проверяет доступность брокера сообщений Kafka без раскрытия учётных данных и адресов.
 */
@Slf4j
@Component
@ConditionalOnKafkaEnabled
public class KafkaHealthComponent implements HealthIndicatorPort {

    private final KafkaAdmin kafkaAdmin;
    private final int validationTimeoutMs;
    private final Function<Map<String, Object>, AdminClient> adminClientFactory;

    @Autowired
    public KafkaHealthComponent(
            KafkaAdmin kafkaAdmin,
            @Value("${app.health.kafka.validation-timeout-ms:2000}") int validationTimeoutMs
    ) {
        this(kafkaAdmin, validationTimeoutMs, AdminClient::create);
    }

    KafkaHealthComponent(
            KafkaAdmin kafkaAdmin,
            int validationTimeoutMs,
            Function<Map<String, Object>, AdminClient> adminClientFactory
    ) {
        this.kafkaAdmin = kafkaAdmin;
        this.validationTimeoutMs = Math.max(500, validationTimeoutMs);
        this.adminClientFactory = adminClientFactory;
    }

    @Override
    public String getComponentName() {
        return "messageBroker";
    }

    @Override
    public ServiceComponentHealth checkHealth() {
        try (AdminClient client = adminClientFactory.apply(kafkaAdmin.getConfigurationProperties())) {
            client.describeCluster(new DescribeClusterOptions().timeoutMs(validationTimeoutMs))
                    .clusterId()
                    .get(validationTimeoutMs, TimeUnit.MILLISECONDS);
            return ServiceComponentHealth.up();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return ServiceComponentHealth.unknown("health check interrupted");
        } catch (Exception e) {
            log.warn("Kafka broker health check failed ({})", e.getClass().getSimpleName());
            return ServiceComponentHealth.down("broker unavailable");
        }
    }
}
