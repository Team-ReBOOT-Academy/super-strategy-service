package ru.ssp55.superstrategyservice.health.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.health.application.CheckComponentHealthService;
import ru.ssp55.superstrategyservice.health.port.in.CheckHealthUseCase;
import ru.ssp55.superstrategyservice.health.port.out.HealthIndicatorPort;

import java.util.List;

/**
 * Сборка Spring-бинов диагностики состояния сервиса ({@code GET /health}).
 */
@Configuration
public class HealthConfig {

    @Bean
    public CheckHealthUseCase checkHealthUseCase(
            List<HealthIndicatorPort> components,
            @Value("${spring.application.name:super-strategy-service}") String serviceName,
            @Value("${spring.application.version:1.0.0}") String serviceVersion
    ) {
        return new CheckComponentHealthService(components, serviceName, serviceVersion);
    }
}
