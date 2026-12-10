package ru.ssp55.superstrategyservice.registration.application;

import lombok.extern.slf4j.Slf4j;
import ru.ssp55.superstrategyservice.registration.domain.model.HeartbeatSnapshot;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationSession;
import ru.ssp55.superstrategyservice.shared.domain.metrics.RuntimeActivityCounters;
import ru.ssp55.superstrategyservice.registration.port.in.SendHeartbeatUseCase;
import ru.ssp55.superstrategyservice.registration.port.out.HeartbeatEventPublisher;

import java.time.Clock;
import java.util.Map;
import java.util.Objects;

/**
 * Сценарий периодической отправки сигнала активности ({@code account.service.heartbeat}).
 */
@Slf4j
public class SendHeartbeatService implements SendHeartbeatUseCase {

    private final RegistrationSession session;
    private final RuntimeActivityCounters counters;
    private final HeartbeatEventPublisher publisher;
    private final String appVersion;
    private final Clock clock;

    public SendHeartbeatService(
            RegistrationSession session,
            RuntimeActivityCounters counters,
            HeartbeatEventPublisher publisher,
            String appVersion,
            Clock clock
    ) {
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.counters = Objects.requireNonNull(counters, "counters must not be null");
        this.publisher = Objects.requireNonNull(publisher, "publisher must not be null");
        this.appVersion = appVersion == null || appVersion.isBlank() ? "1.0.0" : appVersion;
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    public void sendHeartbeatIfRegistered() {
        if (!session.isRegistered()) {
            return;
        }

        RuntimeActivityCounters.Snapshot activity = counters.snapshot();
        HeartbeatSnapshot snapshot = new HeartbeatSnapshot(
                session.getIdentity(),
                session.getInstanceId(),
                "UP",
                session.getStartedAt(),
                clock.instant(),
                activity.processedCandles(),
                activity.publishedRecommendations(),
                activity.lastProcessedSequenceNumber(),
                Map.of("appVersion", appVersion)
        );

        try {
            publisher.publishHeartbeat(snapshot);
            log.debug(
                    "Sent heartbeat: instanceId={}, processedCandles={}, publishedRecommendations={}, lastSequence={}",
                    snapshot.instanceId(),
                    snapshot.processedCandles(),
                    snapshot.publishedRecommendations(),
                    snapshot.lastProcessedSequenceNumber()
            );
        } catch (Exception e) {
            log.warn(
                    "Failed to send heartbeat: instanceId={}, error={}",
                    snapshot.instanceId(),
                    e.getClass().getSimpleName()
            );
        }
    }
}
