package ru.ssp55.superstrategyservice.registration.port.out;

import ru.ssp55.superstrategyservice.registration.domain.model.HeartbeatSnapshot;

/**
 * Исходящий порт отправки периодического сигнала активности сервиса.
 */
public interface HeartbeatEventPublisher {

    void publishHeartbeat(HeartbeatSnapshot snapshot);
}
