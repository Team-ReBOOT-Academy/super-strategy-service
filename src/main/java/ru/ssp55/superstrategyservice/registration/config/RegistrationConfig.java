package ru.ssp55.superstrategyservice.registration.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.registration.application.ManageRegistrationService;
import ru.ssp55.superstrategyservice.registration.application.SendHeartbeatService;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationSession;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.registration.port.in.ManageRegistrationUseCase;
import ru.ssp55.superstrategyservice.registration.port.in.SendHeartbeatUseCase;
import ru.ssp55.superstrategyservice.registration.port.out.HeartbeatEventPublisher;
import ru.ssp55.superstrategyservice.registration.port.out.RegistrationEventPublisher;

import java.time.Clock;
import java.util.UUID;

/**
 * Сборка Spring-бинов регистрации и heartbeat (активируется при включённой Kafka).
 */
@Configuration
@ConditionalOnKafkaEnabled
@EnableScheduling
@EnableConfigurationProperties(PlatformIdentityProperties.class)
public class RegistrationConfig {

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
        return new ManageRegistrationService(registrationSession, registrationEventPublisher, systemClock);
    }

    @Bean
    public SendHeartbeatUseCase sendHeartbeatUseCase(
            RegistrationSession registrationSession,
            RuntimeActivityCounters runtimeActivityCounters,
            HeartbeatEventPublisher heartbeatEventPublisher,
            @Value("${spring.application.version:1.0.0}") String appVersion,
            Clock systemClock
    ) {
        return new SendHeartbeatService(
                registrationSession,
                runtimeActivityCounters,
                heartbeatEventPublisher,
                appVersion,
                systemClock
        );
    }
}
