package ru.ssp55.superstrategyservice.port.out;

/**
 * Порт проверки допуска сервиса к публикации торговых рекомендаций.
 */
@FunctionalInterface
public interface PublishEligibilityPort {

    boolean canPublishRecommendations();
}
