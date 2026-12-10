package ru.ssp55.superstrategyservice.registration.domain.model;


import ru.ssp55.superstrategyservice.shared.domain.model.ServiceIdentity;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/**
 * Снимок состояния текущего процесса для публикации {@code account.service.heartbeat}.
 */
public record HeartbeatSnapshot(
        ServiceIdentity identity,
        String instanceId,
        String status,
        Instant startedAt,
        Instant sentAt,
        long processedCandles,
        long publishedRecommendations,
        Long lastProcessedSequenceNumber,
        Map<String, Object> metadata
) {

    public HeartbeatSnapshot {
        Objects.requireNonNull(identity, "identity must not be null");
        Objects.requireNonNull(instanceId, "instanceId must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(startedAt, "startedAt must not be null");
        Objects.requireNonNull(sentAt, "sentAt must not be null");
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
