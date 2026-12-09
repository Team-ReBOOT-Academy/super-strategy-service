package ru.ssp55.superstrategyservice.port.in;

import ru.ssp55.superstrategyservice.core.health.ServiceHealth;

/**
 * Входящий порт проверки работоспособности сервиса и подключённых компонентов.
 */
public interface CheckHealthUseCase {

    ServiceHealth checkHealth();
}
