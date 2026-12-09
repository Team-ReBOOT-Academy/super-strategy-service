package ru.ssp55.superstrategyservice.registration.app;

import ru.ssp55.superstrategyservice.registration.core.RegistrationRequestCommand;

/**
 * Исходящий порт публикации запроса регистрации и проверки готовности подписки на ответы.
 */
public interface RegistrationEventPublisher {

    boolean isResultListenerReady();

    void publishRegistrationRequest(RegistrationRequestCommand command);
}
