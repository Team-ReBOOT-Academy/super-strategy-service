package ru.ssp55.superstrategyservice.market.adapter;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import ru.ssp55.superstrategyservice.market.app.MarketCandleHandler;
import ru.ssp55.superstrategyservice.market.app.ReceiveMarketCandleUseCase;
import ru.ssp55.superstrategyservice.shared.adapter.kafka.ConditionalOnKafkaEnabled;
import ru.ssp55.superstrategyservice.shared.core.RuntimeActivityCounters;

import java.util.List;

/**
 * Сборка Spring-бинов контекста приёма рыночных свечей.
 */
@Configuration
@ConditionalOnKafkaEnabled
public class MarketConfig {

    @Bean
    public MarketCandleMapper marketCandleMapper() {
        return new MarketCandleMapper();
    }

    @Bean
    public ReceiveMarketCandleUseCase receiveMarketCandleUseCase(
            RuntimeActivityCounters counters,
            List<MarketCandleHandler> handlers
    ) {
        return new ReceiveMarketCandleUseCase(counters, handlers);
    }
}
