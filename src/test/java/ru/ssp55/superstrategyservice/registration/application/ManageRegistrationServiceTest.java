package ru.ssp55.superstrategyservice.registration.application;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationOutcome;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationRequestCommand;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationResultStatus;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationSession;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationStatus;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.registration.port.out.RegistrationEventPublisher;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ManageRegistrationServiceTest {

    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-09T10:00:05Z"), ZoneOffset.UTC);

    private static ServiceIdentity identity() {
        return new ServiceIdentity(
                "plotskiy-ra",
                "Плоцкий Роман",
                "МПБ-401",
                "super-strategy-service",
                "Multi-Strategy Service",
                "super-strategy-service",
                "secret-key",
                "desc"
        );
    }

    @Test
    void postponesRegistrationUntilResultListenerIsReady() {
        var session = new RegistrationSession(identity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        var published = new ArrayList<RegistrationRequestCommand>();
        var publisher = new FakePublisher(false, published, false);
        var useCase = new ManageRegistrationService(session, publisher, FIXED_CLOCK);

        useCase.attemptRegistration();

        assertThat(published).isEmpty();
        assertThat(useCase.getStatus()).isEqualTo(RegistrationStatus.PENDING);
    }

    @Test
    void sendsAttemptAndTransitionsToRegisteredWhenConfirmed() {
        var session = new RegistrationSession(identity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        var published = new ArrayList<RegistrationRequestCommand>();
        var publisher = new FakePublisher(true, published, false);
        var useCase = new ManageRegistrationService(session, publisher, FIXED_CLOCK);

        useCase.attemptRegistration();

        assertThat(published).hasSize(1);
        RegistrationRequestCommand sent = published.getFirst();
        assertThat(sent.occurredAt()).isEqualTo(FIXED_CLOCK.instant());

        useCase.handleRegistrationOutcome(new RegistrationOutcome(
                "res-1",
                sent.correlationId(),
                sent.eventId(),
                "plotskiy-ra",
                "МПБ-401",
                "super-strategy-service",
                "super-strategy-service",
                RegistrationResultStatus.REGISTERED,
                "Account service has been registered."
        ));

        assertThat(useCase.getStatus()).isEqualTo(RegistrationStatus.REGISTERED);
        assertThat(useCase.canPublishRecommendations()).isTrue();

        // Повторный вызов после регистрации больше не отправляет запросы
        useCase.attemptRegistration();
        assertThat(published).hasSize(1);
    }

    @Test
    void staysPendingAndDoesNotCrashWhenPublisherThrows() {
        var session = new RegistrationSession(identity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        var publisher = new FakePublisher(true, new ArrayList<>(), true);
        var useCase = new ManageRegistrationService(session, publisher, FIXED_CLOCK);

        useCase.attemptRegistration();

        assertThat(useCase.getStatus()).isEqualTo(RegistrationStatus.PENDING);
        assertThat(useCase.canPublishRecommendations()).isFalse();
    }

    private record FakePublisher(
            boolean ready,
            List<RegistrationRequestCommand> sent,
            boolean shouldFail
    ) implements RegistrationEventPublisher {

        @Override
        public boolean isResultListenerReady() {
            return ready;
        }

        @Override
        public void publishRegistrationRequest(RegistrationRequestCommand command) {
            if (shouldFail) {
                throw new IllegalStateException("broker down");
            }
            sent.add(command);
        }
    }
}
