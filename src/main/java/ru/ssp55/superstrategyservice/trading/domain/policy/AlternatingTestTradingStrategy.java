package ru.ssp55.superstrategyservice.trading.domain.policy;


import ru.ssp55.superstrategyservice.trading.domain.model.StrategyType;
import ru.ssp55.superstrategyservice.trading.domain.model.CandleStreamKey;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.DataQuality;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Тестовая стратегия для проверки сквозного прохождения сделок на платформе:
 * для каждой пары {@code runId + ticker} на каждом тике чередует {@code BUY} и {@code SELL}.
 */
public class AlternatingTestTradingStrategy implements TradingStrategy {

    private static final double TEST_CONFIDENCE = 0.75;

    private final int defaultLots;
    private final ConcurrentHashMap<CandleStreamKey, AtomicLong> tickCounters = new ConcurrentHashMap<>();

    public AlternatingTestTradingStrategy(int defaultLots) {
        if (defaultLots <= 0) {
            throw new IllegalArgumentException("defaultLots must be positive");
        }
        this.defaultLots = defaultLots;
    }

    @Override
    public RecommendationDecision evaluate(MarketCandle candle) {
        Objects.requireNonNull(candle, "candle must not be null");
        long step = tickCounters
                .computeIfAbsent(candle.streamKey(), k -> new AtomicLong(0))
                .incrementAndGet();

        RecommendationSignal signal = (step % 2L == 1L)
                ? RecommendationSignal.BUY
                : RecommendationSignal.SELL;

        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("strategy", StrategyType.ALTERNATING.name());
        metadata.put("step", step);
        metadata.put("sessionPhase", candle.sessionPhase().name());

        return new RecommendationDecision(
                signal,
                TEST_CONFIDENCE,
                defaultLots,
                DataQuality.OK,
                "Тестовая стратегия ALTERNATING: чередование сигнала (шаг #" + step + " -> " + signal + ").",
                metadata
        );
    }
}
