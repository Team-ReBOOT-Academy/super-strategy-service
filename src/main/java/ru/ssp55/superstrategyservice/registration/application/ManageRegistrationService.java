package ru.ssp55.superstrategyservice.registration.application;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationOutcome;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationRequestCommand;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationSession;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationStatus;
import ru.ssp55.superstrategyservice.registration.port.in.ManageRegistrationUseCase;
import ru.ssp55.superstrategyservice.registration.port.out.RegistrationEventPublisher;

import java.time.Clock;
import java.util.Objects;
import java.util.UUID;

/**
 * Сценарий регистрации сервиса на платформе Trading Replay и обработки ответа.
 */
@Slf4j
public class ManageRegistrationService implements ManageRegistrationUseCase {

    private final RegistrationSession session;
    private final RegistrationEventPublisher publisher;
    private final Clock clock;

    public ManageRegistrationService(
            RegistrationSession session,
            RegistrationEventPublisher publisher,
            Clock clock
    ) {
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public void attemptRegistration() {
        if (!session.needsRegistrationAttempt()) {
            return;
        }
        if (!publisher.isResultListenerReady()) {
            log.debug("Registration result listener is not assigned yet; postponing registration request");
            return;
        }

        String eventId = UUID.randomUUID().toString();
        String correlationId = "reg-" + session.getIdentity().accountId() + "-" + eventId.substring(0, 8);
        RegistrationRequestCommand command = session.createAttempt(eventId, correlationId, clock.instant());

        try {
            publisher.publishRegistrationRequest(command);
            log.info(
                    "Sent registration request: eventId={}, correlationId={}, accountId={}, groupId={}, strategyId={}, serviceName={}",
                    command.eventId(),
                    command.correlationId(),
                    command.identity().accountId(),
                    command.identity().groupId(),
                    command.identity().strategyId(),
                    command.identity().serviceName()
            );
        } catch (Exception e) {
            log.warn(
                    "Failed to send registration request: eventId={}, correlationId={}, error={}",
                    command.eventId(),
                    command.correlationId(),
                    e.getClass().getSimpleName()
            );
        }
    }

    public void handleRegistrationOutcome(RegistrationOutcome outcome) {
        if (outcome == null) {
            return;
        }
        boolean applied = session.applyOutcome(outcome);
        if (!applied) {
            log.debug(
                    "Ignored registration outcome: eventId={}, causationId={}, accountId={}, strategyId={}, status={}",
                    outcome.eventId(),
                    outcome.causationId(),
                    outcome.accountId(),
                    outcome.strategyId(),
                    outcome.status()
            );
            return;
        }

        if (session.getStatus() == RegistrationStatus.REGISTERED) {
            log.info(
                    "Registration confirmed: eventId={}, causationId={}, accountId={}, groupId={}, strategyId={}, serviceName={}, reason={}",
                    outcome.eventId(),
                    outcome.causationId(),
                    outcome.accountId(),
                    outcome.groupId(),
                    outcome.strategyId(),
                    outcome.serviceName(),
                    outcome.reason()
            );
        } else if (session.getStatus() == RegistrationStatus.REJECTED) {
            log.error(
                    "Registration REJECTED: eventId={}, causationId={}, accountId={}, strategyId={}, reason={}. Recommendations publishing is blocked.",
                    outcome.eventId(),
                    outcome.causationId(),
                    outcome.accountId(),
                    outcome.strategyId(),
                    outcome.reason()
            );
        }
    }

    public boolean canPublishRecommendations() {
        return session.canPublishRecommendations();
    }

    public RegistrationStatus getStatus() {
        return session.getStatus();
    }
}
