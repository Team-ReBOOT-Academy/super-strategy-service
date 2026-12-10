package ru.ssp55.superstrategyservice.shared.adapter.common.kafka;

import org.springframework.context.annotation.Conditional;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Помечает Spring-компоненты и конфигурации, требующие настроенного подключения к Kafka.
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@Documented
@Conditional(KafkaEnabledCondition.class)
public @interface ConditionalOnKafkaEnabled {
}
