package ru.ssp55.superstrategyservice.health.adapter.out.persistence;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.health.port.out.HealthIndicatorPort;
import ru.ssp55.superstrategyservice.health.domain.model.ServiceComponentHealth;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Проверяет доступность реляционной базы данных через DataSource.
 */
@Slf4j
@Component
public class DatabaseHealthComponent implements HealthIndicatorPort {

    private final DataSource dataSource;
    private final int validationTimeoutSeconds;

    public DatabaseHealthComponent(
            DataSource dataSource,
            @Value("${app.health.database.validation-timeout-seconds:2}") int validationTimeoutSeconds
    ) {
        this.dataSource = dataSource;
        this.validationTimeoutSeconds = Math.max(1, validationTimeoutSeconds);
    }

    @Override
    public String getComponentName() {
        return "database";
    }

    @Override
    public ServiceComponentHealth checkHealth() {
        try (Connection connection = dataSource.getConnection()) {
            if (connection.isValid(validationTimeoutSeconds)) {
                return ServiceComponentHealth.up();
            }
            return ServiceComponentHealth.down("connection validation failed");
        } catch (SQLException e) {
            log.warn("Database health check failed ({})", e.getClass().getSimpleName());
            return ServiceComponentHealth.down("connection unavailable");
        }
    }
}
