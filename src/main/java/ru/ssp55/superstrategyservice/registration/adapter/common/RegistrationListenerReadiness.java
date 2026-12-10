package ru.ssp55.superstrategyservice.registration.adapter.common;


import ru.ssp55.superstrategyservice.shared.adapter.common.kafka.ConditionalOnKafkaEnabled;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Общий синхронизатор готовности слушателя ответов регистрации,
 * исключающий прямую зависимость между входящим и исходящим адаптерами Kafka.
 */
@Slf4j
@Component
@ConditionalOnKafkaEnabled
public class RegistrationListenerReadiness {

    private final AtomicBoolean ready = new AtomicBoolean(false);

    public void markReady(String topic) {
        if (ready.compareAndSet(false, true)) {
            log.info("Kafka registration result listener is ready on topic={}", topic);
        }
    }

    public boolean isReady() {
        return ready.get();
    }
}
