package ru.ssp55.superstrategyservice.core.registration;

/**
 * Внутреннее состояние сессии регистрации текущего запуска сервиса.
 */
public enum RegistrationStatus {
    PENDING,
    REGISTERED,
    REJECTED
}
