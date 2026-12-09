package ru.ssp55.superstrategyservice.registration.core;

/**
 * Внутреннее состояние сессии регистрации текущего запуска сервиса.
 */
public enum RegistrationStatus {
    PENDING,
    REGISTERED,
    REJECTED
}
