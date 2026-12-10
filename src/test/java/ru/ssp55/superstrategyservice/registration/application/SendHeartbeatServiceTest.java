package ru.ssp55.superstrategyservice.registration.application;

import org.junit.jupiter.api.Test;
import ru.ssp55.superstrategyservice.registration.domain.model.HeartbeatSnapshot;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationOutcome;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationResultStatus;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationSession;
import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SendHeartbeatServiceTest {

    private static final Instant STARTED_AT = Instant.parse("2026-12-09T10:00:00Z");
    private static final Instant SENT_AT = Instant.parse("2026-12-09T10:00:05Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(SENT_AT, ZoneOffset.UTC);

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
    void doesNotSendHeartbeatBeforeRegistrationIsConfirmed() {
        var session = new RegistrationSession(identity(), "inst-1", STARTED_AT);
        var counters = new RuntimeActivityCounters();
        List<HeartbeatSnapshot> sent = new ArrayList<>();
        var useCase = new SendHeartbeatService(session, counters, sent::add, "1.0.0", FIXED_CLOCK);

        useCase.sendHeartbeatIfRegistered();

        assertThat(sent).isEmpty();
    }

    @Test
    void sendsHeartbeatWithActivityCountersAfterRegistration() {
        var session = new RegistrationSession(identity(), "inst-1", STARTED_AT);
        var cmd = session.createAttempt("req-1", "corr-1", STARTED_AT);
        session.applyOutcome(new RegistrationOutcome(
                "res-1", cmd.correlationId(), cmd.eventId(),
                "plotskiy-ra", "МПБ-401", "super-strategy-service", "super-strategy-service",
                RegistrationResultStatus.REGISTERED, "ok"
        ));

        var counters = new RuntimeActivityCounters();
        counters.recordCandleProcessed(51L);
        counters.recordRecommendationPublished();

        List<HeartbeatSnapshot> sent = new ArrayList<>();
        var useCase = new SendHeartbeatService(session, counters, sent::add, "1.0.0", FIXED_CLOCK);

        useCase.sendHeartbeatIfRegistered();

        assertThat(sent).hasSize(1);
        HeartbeatSnapshot hb = sent.getFirst();
        assertThat(hb.instanceId()).isEqualTo("inst-1");
        assertThat(hb.status()).isEqualTo("UP");
        assertThat(hb.startedAt()).isEqualTo(STARTED_AT);
        assertThat(hb.sentAt()).isEqualTo(SENT_AT);
        assertThat(hb.processedCandles()).isEqualTo(1L);
        assertThat(hb.publishedRecommendations()).isEqualTo(1L);
        assertThat(hb.lastProcessedSequenceNumber()).isEqualTo(51L);
        assertThat(hb.metadata()).containsEntry("appVersion", "1.0.0");
    }
}
