package ru.ssp55.superstrategyservice.trading.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Конфигурация активной торговой стратегии и параметров {@code EMA Crossover}.
 */
@ConfigurationProperties(prefix = "app.strategy")
public record StrategyProperties(
        String active,
        int emaFastPeriod,
        int emaSlowPeriod,
        int defaultLots,
        double confidenceScale
) {
}
