package ru.ssp55.superstrategyservice.registration.domain.model;


import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RegistrationSessionTest {

    private static ServiceIdentity sampleIdentity() {
        return new ServiceIdentity(
                "plotskiy-ra",
                "Плоцкий Роман",
                "МПБ-401",
                "super-strategy-service",
                "Multi-Strategy Service",
                "super-strategy-service",
                "secret-key-123",
                "desc"
        );
    }

    @Test
    void serviceIdentityRejectsBlankRequiredFieldsAndMasksSecretKey() {
        assertThatThrownBy(() -> new ServiceIdentity(
                " ", "name", "МПБ-401", "strat", "Name", "svc", "key", ""
        )).isInstanceOf(IllegalArgumentException.class);

        ServiceIdentity identity = sampleIdentity();
        assertThat(identity.toString()).doesNotContain("secret-key-123").contains("secretKey=***");
    }

    @Test
    void transitionsToRegisteredOnlyOnMatchingOutcomeWithTrackedCausationId() {
        var session = new RegistrationSession(sampleIdentity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        session.createAttempt("req-1", "corr-1", Instant.parse("2026-12-09T10:00:01Z"));

        // Чужой аккаунт игнорируется
        boolean foreign = session.applyOutcome(new RegistrationOutcome(
                "res-1", "corr-1", "req-1",
                "other-student", "МПБ-401", "super-strategy-service", "super-strategy-service",
                RegistrationResultStatus.REGISTERED, "ok"
        ));
        assertThat(foreign).isFalse();
        assertThat(session.getStatus()).isEqualTo(RegistrationStatus.PENDING);

        // Устаревший causationId игнорируется
        boolean stale = session.applyOutcome(new RegistrationOutcome(
                "res-2", "corr-0", "req-old",
                "plotskiy-ra", "МПБ-401", "super-strategy-service", "super-strategy-service",
                RegistrationResultStatus.REGISTERED, "ok"
        ));
        assertThat(stale).isFalse();
        assertThat(session.getStatus()).isEqualTo(RegistrationStatus.PENDING);

        // Свой ответ переводит в REGISTERED
        boolean accepted = session.applyOutcome(new RegistrationOutcome(
                "res-3", "corr-1", "req-1",
                "plotskiy-ra", "МПБ-401", "super-strategy-service", "super-strategy-service",
                RegistrationResultStatus.REGISTERED, "Registered"
        ));
        assertThat(accepted).isTrue();
        assertThat(session.getStatus()).isEqualTo(RegistrationStatus.REGISTERED);
        assertThat(session.isRegistered()).isTrue();
        assertThat(session.canPublishRecommendations()).isTrue();
        assertThat(session.needsRegistrationAttempt()).isFalse();
    }

    @Test
    void blocksRecommendationsWhenRejected() {
        var session = new RegistrationSession(sampleIdentity(), "inst-1", Instant.parse("2026-12-09T10:00:00Z"));
        session.createAttempt("req-1", "corr-1", Instant.parse("2026-12-09T10:00:01Z"));

        boolean rejected = session.applyOutcome(new RegistrationOutcome(
                "res-1", "corr-1", "req-1",
                "plotskiy-ra", "МПБ-401", "super-strategy-service", "super-strategy-service",
                RegistrationResultStatus.REJECTED, "Invalid key"
        ));

        assertThat(rejected).isTrue();
        assertThat(session.getStatus()).isEqualTo(RegistrationStatus.REJECTED);
        assertThat(session.canPublishRecommendations()).isFalse();
        assertThat(session.needsRegistrationAttempt()).isFalse();
        assertThat(session.getLastReason()).isEqualTo("Invalid key");
    }
}
