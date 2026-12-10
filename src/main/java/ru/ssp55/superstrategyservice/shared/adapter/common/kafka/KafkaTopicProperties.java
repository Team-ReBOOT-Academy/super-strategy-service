package ru.ssp55.superstrategyservice.shared.adapter.common.kafka;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Имена топиков Kafka, используемых для обмена событиями с платформой Trading Replay.
 */
@ConfigurationProperties(prefix = "app.kafka.topics")
public record KafkaTopicProperties(
        String registrationRequest,
        String registrationResult,
        String heartbeat,
        String candles,
        String recommendationCreated,
        String recommendationResult
) {
}
