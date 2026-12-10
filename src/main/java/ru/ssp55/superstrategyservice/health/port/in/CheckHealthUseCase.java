package ru.ssp55.superstrategyservice.health.port.in;

import ru.ssp55.superstrategyservice.health.domain.model.ServiceHealth;

/**
 * Входящий порт проверки работоспособности сервиса и подключённых компонентов.
 */
public interface CheckHealthUseCase {

    ServiceHealth checkHealth();
}
