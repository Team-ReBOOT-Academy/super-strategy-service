package ru.ssp55.superstrategyservice.registration.domain.model;

/**
 * Внутреннее состояние сессии регистрации текущего запуска сервиса.
 */
public enum RegistrationStatus {
    PENDING,
    REGISTERED,
    REJECTED
}
