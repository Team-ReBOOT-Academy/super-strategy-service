package ru.ssp55.superstrategyservice.registration.domain.model;


import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import java.time.Instant;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Доменный агрегат сессии регистрации: хранит {@code instanceId}, отправленные попытки и
 * проверяет инварианты перехода {@code PENDING -> REGISTERED / REJECTED}.
 */
public class RegistrationSession {

    private static final int MAX_TRACKED_ATTEMPTS = 50;

    private final ServiceIdentity identity;
    private final String instanceId;
    private final Instant startedAt;
    private final Deque<String> attemptOrder = new ArrayDeque<>();
    private final Set<String> sentRequestEventIds = new HashSet<>();

    private RegistrationStatus status = RegistrationStatus.PENDING;
    private String lastReason;

    public RegistrationSession(ServiceIdentity identity, String instanceId, Instant startedAt) {
        this.identity = Objects.requireNonNull(identity, "identity must not be null");
        this.instanceId = Objects.requireNonNull(instanceId, "instanceId must not be null");
        this.startedAt = Objects.requireNonNull(startedAt, "startedAt must not be null");
    }

    public synchronized RegistrationRequestCommand createAttempt(
            String eventId,
            String correlationId,
            Instant occurredAt
    ) {
        if (sentRequestEventIds.add(eventId)) {
            attemptOrder.addLast(eventId);
            while (attemptOrder.size() > MAX_TRACKED_ATTEMPTS) {
                String oldest = attemptOrder.removeFirst();
                sentRequestEventIds.remove(oldest);
            }
        }
        return new RegistrationRequestCommand(eventId, correlationId, occurredAt, identity);
    }

    /**
     * Применяет ответ платформы только если он адресован этому сервису и отвечает на нашу попытку.
     *
     * @return {@code true}, если состояние изменилось; {@code false}, если ответ чужой, устаревший или повторный
     */
    public synchronized boolean applyOutcome(RegistrationOutcome outcome) {
        if (outcome == null || status != RegistrationStatus.PENDING) {
            return false;
        }
        if (!matchesIdentity(outcome)) {
            return false;
        }
        if (outcome.causationId() == null || !sentRequestEventIds.contains(outcome.causationId())) {
            return false;
        }
        if (outcome.status() == RegistrationResultStatus.REGISTERED) {
            status = RegistrationStatus.REGISTERED;
            lastReason = outcome.reason();
            return true;
        }
        if (outcome.status() == RegistrationResultStatus.REJECTED) {
            status = RegistrationStatus.REJECTED;
            lastReason = outcome.reason();
            return true;
        }
        return false;
    }

    public synchronized boolean needsRegistrationAttempt() {
        return status == RegistrationStatus.PENDING;
    }

    public synchronized boolean isRegistered() {
        return status == RegistrationStatus.REGISTERED;
    }

    public synchronized boolean canPublishRecommendations() {
        return status == RegistrationStatus.REGISTERED;
    }

    public synchronized RegistrationStatus getStatus() {
        return status;
    }

    public synchronized String getLastReason() {
        return lastReason;
    }

    public ServiceIdentity getIdentity() {
        return identity;
    }

    public String getInstanceId() {
        return instanceId;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    private boolean matchesIdentity(RegistrationOutcome outcome) {
        return identity.accountId().equals(outcome.accountId())
                && identity.strategyId().equals(outcome.strategyId())
                && identity.serviceName().equals(outcome.serviceName());
    }
}
