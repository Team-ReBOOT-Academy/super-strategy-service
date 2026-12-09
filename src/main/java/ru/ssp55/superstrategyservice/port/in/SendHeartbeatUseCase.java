package ru.ssp55.superstrategyservice.port.in;

/**
 * Входящий порт периодической отправки сигнала активности ({@code account.service.heartbeat}).
 */
public interface SendHeartbeatUseCase {

    void sendHeartbeatIfRegistered();
}
