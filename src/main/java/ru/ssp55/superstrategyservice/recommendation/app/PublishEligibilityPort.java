package ru.ssp55.superstrategyservice.recommendation.app;

/**
 * Порт проверки допуска сервиса к публикации торговых рекомендаций.
 */
@FunctionalInterface
public interface PublishEligibilityPort {

    boolean canPublishRecommendations();
}
