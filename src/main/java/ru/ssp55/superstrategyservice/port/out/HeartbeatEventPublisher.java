package ru.ssp55.superstrategyservice.port.out;

import ru.ssp55.superstrategyservice.core.registration.HeartbeatSnapshot;

/**
 * Исходящий порт отправки периодического сигнала активности сервиса.
 */
public interface HeartbeatEventPublisher {

    void publishHeartbeat(HeartbeatSnapshot snapshot);
}
