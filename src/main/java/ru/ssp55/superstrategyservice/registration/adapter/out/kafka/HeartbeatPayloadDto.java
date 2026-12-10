package ru.ssp55.superstrategyservice.registration.adapter.out.kafka;

import java.time.Instant;
import java.util.Map;

/**
 * JSON payload события {@code account.service.heartbeat}.
 */
public record HeartbeatPayloadDto(
        String secretKey,
        String accountId,
        String groupId,
        String strategyId,
        String serviceName,
        String instanceId,
        String status,
        Instant startedAt,
        Instant sentAt,
        long processedCandles,
        long publishedRecommendations,
        Long lastProcessedSequenceNumber,
        Map<String, Object> metadata
) {
}
