package ru.ssp55.superstrategyservice.shared.adapter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.shared.core.RuntimeActivityCounters;

import java.time.Clock;

/**
 * Базовые общие инфраструктурные бины времени и счётчиков активности сервиса.
 */
@Configuration
public class SharedRuntimeConfig {

    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    public RuntimeActivityCounters runtimeActivityCounters() {
        return new RuntimeActivityCounters();
    }
}
