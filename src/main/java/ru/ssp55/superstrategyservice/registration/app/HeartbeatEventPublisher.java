package ru.ssp55.superstrategyservice.registration.app;

import ru.ssp55.superstrategyservice.registration.core.HeartbeatSnapshot;

/**
 * Исходящий порт отправки периодического сигнала активности сервиса.
 */
public interface HeartbeatEventPublisher {

    void publishHeartbeat(HeartbeatSnapshot snapshot);
}
