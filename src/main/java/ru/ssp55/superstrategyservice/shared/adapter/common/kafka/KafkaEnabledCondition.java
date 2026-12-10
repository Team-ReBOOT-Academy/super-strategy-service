package ru.ssp55.superstrategyservice.shared.adapter.common.kafka;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.type.AnnotatedTypeMetadata;
import org.springframework.util.StringUtils;

/**
 * Активирует Kafka-адаптеры только при {@code app.kafka.enabled=true} и непустом адресе брокера.
 */
public class KafkaEnabledCondition implements Condition {

    @Override
    public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
        boolean enabled = context.getEnvironment().getProperty("app.kafka.enabled", Boolean.class, true);
        String bootstrapServers = context.getEnvironment().getProperty("app.kafka.bootstrap-servers", "");
        return enabled && StringUtils.hasText(bootstrapServers);
    }
}
