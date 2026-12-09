package ru.ssp55.superstrategyservice.port.out;

import ru.ssp55.superstrategyservice.core.registration.RegistrationRequestCommand;

/**
 * Исходящий порт публикации запроса регистрации и проверки готовности подписки на ответы.
 */
public interface RegistrationEventPublisher {

    boolean isResultListenerReady();

    void publishRegistrationRequest(RegistrationRequestCommand command);
}
