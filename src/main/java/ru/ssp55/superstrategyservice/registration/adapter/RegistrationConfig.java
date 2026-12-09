package ru.ssp55.superstrategyservice.registration.adapter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import ru.ssp55.superstrategyservice.registration.app.HeartbeatEventPublisher;
import ru.ssp55.superstrategyservice.registration.app.ManageRegistrationUseCase;
import ru.ssp55.superstrategyservice.registration.app.RegistrationEventPublisher;
import ru.ssp55.superstrategyservice.registration.app.SendHeartbeatUseCase;
import ru.ssp55.superstrategyservice.registration.core.RegistrationSession;
import ru.ssp55.superstrategyservice.registration.core.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.adapter.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.core.RuntimeActivityCounters;

import java.time.Clock;
import java.util.UUID;

/**
 * Сборка Spring-бинов контекста регистрации и heartbeat (активируется при включённой Kafka).
 */
@Configuration
@ConditionalOnKafkaEnabled
@EnableScheduling
@EnableConfigurationProperties(PlatformIdentityProperties.class)
public class RegistrationConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    public RuntimeActivityCounters runtimeActivityCounters() {
        return new RuntimeActivityCounters();
    }

    @Bean
    public ServiceIdentity serviceIdentity(PlatformIdentityProperties properties) {
        return new ServiceIdentity(
                properties.accountId(),
                properties.accountName(),
                properties.groupId(),
                properties.strategyId(),
                properties.strategyName(),
                properties.serviceName(),
                properties.secretKey(),
                properties.description()
        );
    }

    @Bean
    public RegistrationSession registrationSession(ServiceIdentity serviceIdentity, Clock systemClock) {
        return new RegistrationSession(
                serviceIdentity,
                UUID.randomUUID().toString(),
                systemClock.instant()
        );
    }

    @Bean
    public ManageRegistrationUseCase manageRegistrationUseCase(
            RegistrationSession registrationSession,
            RegistrationEventPublisher registrationEventPublisher,
            Clock systemClock
    ) {
        return new ManageRegistrationUseCase(registrationSession, registrationEventPublisher, systemClock);
    }

    @Bean
    public SendHeartbeatUseCase sendHeartbeatUseCase(
            RegistrationSession registrationSession,
            RuntimeActivityCounters runtimeActivityCounters,
            HeartbeatEventPublisher heartbeatEventPublisher,
            @Value("${spring.application.version:1.0.0}") String appVersion,
            Clock systemClock
    ) {
        return new SendHeartbeatUseCase(
                registrationSession,
                runtimeActivityCounters,
                heartbeatEventPublisher,
                appVersion,
                systemClock
        );
    }
}
