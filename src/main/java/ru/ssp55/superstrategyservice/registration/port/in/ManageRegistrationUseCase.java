package ru.ssp55.superstrategyservice.registration.port.in;

import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationOutcome;
import ru.ssp55.superstrategyservice.registration.domain.model.RegistrationStatus;

/**
 * Входящий порт управления регистрацией сервиса на платформе Trading Replay.
 */
public interface ManageRegistrationUseCase {

    void attemptRegistration();

    void handleRegistrationOutcome(RegistrationOutcome outcome);

    boolean canPublishRecommendations();

    RegistrationStatus getStatus();
}
