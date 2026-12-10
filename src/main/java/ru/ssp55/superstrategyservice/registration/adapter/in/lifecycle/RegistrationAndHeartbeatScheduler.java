package ru.ssp55.superstrategyservice.registration.adapter.in.lifecycle;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.registration.port.in.ManageRegistrationUseCase;
import ru.ssp55.superstrategyservice.registration.port.in.SendHeartbeatUseCase;

/**
 * Планировщик повторных попыток регистрации при старте и периодического {@code heartbeat}.
 */
@Component
@ConditionalOnKafkaEnabled
public class RegistrationAndHeartbeatScheduler {

    private final ManageRegistrationUseCase manageRegistrationUseCase;
    private final SendHeartbeatUseCase sendHeartbeatUseCase;

    public RegistrationAndHeartbeatScheduler(
            ManageRegistrationUseCase manageRegistrationUseCase,
            SendHeartbeatUseCase sendHeartbeatUseCase
    ) {
        this.manageRegistrationUseCase = manageRegistrationUseCase;
        this.sendHeartbeatUseCase = sendHeartbeatUseCase;
    }

    @Scheduled(
            initialDelayString = "${app.platform.registration.initial-delay-ms:1000}",
            fixedDelayString = "${app.platform.registration.retry-delay-ms:5000}"
    )
    public void tryRegister() {
        manageRegistrationUseCase.attemptRegistration();
    }

    @Scheduled(
            initialDelayString = "${app.platform.heartbeat.initial-delay-ms:5000}",
            fixedDelayString = "${app.platform.heartbeat.interval-ms:5000}"
    )
    public void sendHeartbeat() {
        sendHeartbeatUseCase.sendHeartbeatIfRegistered();
    }
}
