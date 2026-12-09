package ru.ssp55.superstrategyservice.port.in;

import ru.ssp55.superstrategyservice.core.registration.RegistrationOutcome;
import ru.ssp55.superstrategyservice.core.registration.RegistrationStatus;

/**
 * Входящий порт управления регистрацией сервиса на платформе Trading Replay.
 */
public interface ManageRegistrationUseCase {

    void attemptRegistration();

    void handleRegistrationOutcome(RegistrationOutcome outcome);

    boolean canPublishRecommendations();

    RegistrationStatus getStatus();
}
