package ru.ssp55.superstrategyservice.registration.port.out;

import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationRequestCommand;

/**
 * Исходящий порт публикации запроса регистрации и проверки готовности подписки на ответы.
 */
public interface RegistrationEventPublisher {

    boolean isResultListenerReady();

    void publishRegistrationRequest(RegistrationRequestCommand command);
}
