package ru.ssp55.superstrategyservice.trading.domain.policy;


import ru.ssp55.superstrategyservice.trading.domain.model.StrategyEvaluationResult;
import ru.ssp55.superstrategyservice.trading.domain.model.StreamIndicatorState;
import ru.ssp55.superstrategyservice.trading.domain.model.MarketCandle;
import ru.ssp55.superstrategyservice.trading.domain.model.TradingSessionPhase;
import ru.ssp55.superstrategyservice.trading.domain.model.DataQuality;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationDecision;
import ru.ssp55.superstrategyservice.trading.domain.model.RecommendationSignal;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Чистый детерминированный движок стратегии {@code EMA Crossover (9/21)}.
 * Учитывает только текущую и прошлые свечи, изолирует состояние по {@code runId + ticker + tradingDate},
 * соблюдает фазы торговой сессии и явно закрывает внутридневную позицию в {@code FLATTEN}.
 */
public class EmaCrossoverEngine {

    private static final ZoneId MOSCOW_ZONE = ZoneId.of("Europe/Moscow");

    public StrategyEvaluationResult evaluate(
            MarketCandle candle,
            StreamIndicatorState currentState,
            long currentPositionShares,
            EmaStrategyParameters params
    ) {
        Objects.requireNonNull(candle, "candle must not be null");
        Objects.requireNonNull(params, "params must not be null");

        LocalDate tradingDate = resolveTradingDate(candle);

        if (currentState != null
                && currentState.lastSequenceNumber() != null
                && candle.sequenceNumber() <= currentState.lastSequenceNumber()) {
            Map<String, Object> metadata = new LinkedHashMap<>();
            metadata.put("outOfOrder", true);
            metadata.put("lastProcessedSequenceNumber", currentState.lastSequenceNumber());
            metadata.put("receivedSequenceNumber", candle.sequenceNumber());
            metadata.put("tradingDate", tradingDate.toString());
            return new StrategyEvaluationResult(
                    currentState,
                    new RecommendationDecision(
                            RecommendationSignal.HOLD,
                            0.0,
                            0,
                            DataQuality.DEGRADED,
                            "Нарушение порядка или повтор sequenceNumber=" + candle.sequenceNumber()
                                    + " (ожидался > " + currentState.lastSequenceNumber() + "): безопасный HOLD.",
                            metadata
                    )
            );
        }

        boolean sameTradingDate = currentState != null && tradingDate.equals(currentState.tradingDate());
        List<BigDecimal> nextCloses = new ArrayList<>(sameTradingDate ? currentState.recentCloses() : List.of());
        nextCloses.add(candle.close());
        while (nextCloses.size() > params.windowSize()) {
            nextCloses.removeFirst();
        }

        BigDecimal prevFast = sameTradingDate ? currentState.fastEma() : null;
        BigDecimal prevSlow = sameTradingDate ? currentState.slowEma() : null;

        BigDecimal nextFast = computeNextEma(nextCloses, prevFast, candle.close(), params.fastPeriod());
        BigDecimal nextSlow = computeNextEma(nextCloses, prevSlow, candle.close(), params.slowPeriod());

        var nextState = new StreamIndicatorState(
                candle.streamKey(),
                tradingDate,
                candle.sequenceNumber(),
                nextCloses,
                nextFast,
                nextSlow,
                prevFast,
                prevSlow
        );

        RecommendationDecision decision = decide(
                candle,
                tradingDate,
                nextCloses.size(),
                nextFast,
                nextSlow,
                prevFast,
                prevSlow,
                currentPositionShares,
                params
        );
        return new StrategyEvaluationResult(nextState, decision);
    }

    private static BigDecimal computeNextEma(
            List<BigDecimal> closes,
            BigDecimal prevEma,
            BigDecimal close,
            int period
    ) {
        if (closes.size() < period) {
            return null;
        }
        if (prevEma == null) {
            return EmaCalculator.sma(closes, period);
        }
        return EmaCalculator.nextEma(close, prevEma, period);
    }

    private static RecommendationDecision decide(
            MarketCandle candle,
            LocalDate tradingDate,
            int candlesCollected,
            BigDecimal fastEma,
            BigDecimal slowEma,
            BigDecimal prevFastEma,
            BigDecimal prevSlowEma,
            long currentPositionShares,
            EmaStrategyParameters params
    ) {
        TradingSessionPhase phase = candle.sessionPhase();

        if (phase == TradingSessionPhase.OUTSIDE_MAIN_SESSION) {
            return new RecommendationDecision(
                    RecommendationSignal.HOLD,
                    0.0,
                    0,
                    DataQuality.OK,
                    "Вне основной торговой сессии (OUTSIDE_MAIN_SESSION): открытие позиций запрещено.",
                    baseSessionMetadata(tradingDate, phase)
            );
        }

        if (phase == TradingSessionPhase.FLATTEN) {
            if (currentPositionShares != 0L) {
                RecommendationSignal closeSignal = currentPositionShares > 0L
                        ? RecommendationSignal.SELL
                        : RecommendationSignal.BUY;
                int lotsToClose = (int) Math.max(
                        1L,
                        Math.abs(currentPositionShares) / candle.instrument().lotSize()
                );
                Map<String, Object> metadata = baseSessionMetadata(tradingDate, phase);
                metadata.put("positionEffect", "CLOSE");
                metadata.put("targetPosition", 0);
                metadata.put("currentPositionShares", currentPositionShares);
                return new RecommendationDecision(
                        closeSignal,
                        1.0,
                        lotsToClose,
                        DataQuality.OK,
                        "Закрытие внутридневной позиции (" + currentPositionShares + " бумаг) в фазе FLATTEN.",
                        metadata
                );
            }
            return new RecommendationDecision(
                    RecommendationSignal.HOLD,
                    0.0,
                    0,
                    DataQuality.OK,
                    "Фаза FLATTEN: открытых позиций нет, открытие новых запрещено.",
                    baseSessionMetadata(tradingDate, phase)
            );
        }

        if (phase == TradingSessionPhase.MAIN_SESSION_WARMUP) {
            Map<String, Object> metadata = warmupMetadata(tradingDate, phase, candlesCollected, params.slowPeriod());
            return new RecommendationDecision(
                    RecommendationSignal.HOLD,
                    0.0,
                    0,
                    DataQuality.OK,
                    "Фаза прогрева торговой сессии (MAIN_SESSION_WARMUP): накоплено "
                            + candlesCollected + " из " + params.slowPeriod() + " свечей.",
                    metadata
            );
        }

        if (phase == TradingSessionPhase.UNKNOWN) {
            return new RecommendationDecision(
                    RecommendationSignal.HOLD,
                    0.0,
                    0,
                    DataQuality.OK,
                    "Неизвестная фаза торговой сессии: безопасный режим HOLD.",
                    baseSessionMetadata(tradingDate, phase)
            );
        }

        if (candlesCollected < params.slowPeriod() || fastEma == null || slowEma == null) {
            Map<String, Object> metadata = warmupMetadata(tradingDate, phase, candlesCollected, params.slowPeriod());
            return new RecommendationDecision(
                    RecommendationSignal.HOLD,
                    0.0,
                    0,
                    DataQuality.OK,
                    "Прогрев EMA(" + params.fastPeriod() + "/" + params.slowPeriod() + "): накоплено "
                            + candlesCollected + " из " + params.slowPeriod() + " свечей.",
                    metadata
            );
        }

        Map<String, Object> metadata = baseSessionMetadata(tradingDate, phase);
        metadata.put("windowSize", params.windowSize());
        metadata.put("fastEma", formatDecimal(fastEma));
        metadata.put("slowEma", formatDecimal(slowEma));
        if (prevFastEma != null && prevSlowEma != null) {
            metadata.put("prevFastEma", formatDecimal(prevFastEma));
            metadata.put("prevSlowEma", formatDecimal(prevSlowEma));

            boolean bullishCross = prevFastEma.compareTo(prevSlowEma) <= 0 && fastEma.compareTo(slowEma) > 0;
            boolean bearishCross = prevFastEma.compareTo(prevSlowEma) >= 0 && fastEma.compareTo(slowEma) < 0;

            if (bullishCross) {
                double conf = EmaCalculator.confidence(fastEma, slowEma, params.confidenceScale());
                return new RecommendationDecision(
                        RecommendationSignal.BUY,
                        conf,
                        params.defaultLots(),
                        DataQuality.OK,
                        "Быстрая EMA(" + params.fastPeriod() + ")=" + formatDecimal(fastEma)
                                + " пересекла медленную EMA(" + params.slowPeriod() + ")=" + formatDecimal(slowEma)
                                + " снизу вверх.",
                        metadata
                );
            }
            if (bearishCross) {
                double conf = EmaCalculator.confidence(fastEma, slowEma, params.confidenceScale());
                return new RecommendationDecision(
                        RecommendationSignal.SELL,
                        conf,
                        params.defaultLots(),
                        DataQuality.OK,
                        "Быстрая EMA(" + params.fastPeriod() + ")=" + formatDecimal(fastEma)
                                + " пересекла медленную EMA(" + params.slowPeriod() + ")=" + formatDecimal(slowEma)
                                + " сверху вниз.",
                        metadata
                );
            }
        }

        return new RecommendationDecision(
                RecommendationSignal.HOLD,
                0.0,
                0,
                DataQuality.OK,
                "Пересечения EMA(" + params.fastPeriod() + "/" + params.slowPeriod()
                        + ") нет (fast=" + formatDecimal(fastEma) + ", slow=" + formatDecimal(slowEma) + ").",
                metadata
        );
    }

    private static LocalDate resolveTradingDate(MarketCandle candle) {
        if (candle.tradingDate() != null) {
            return candle.tradingDate();
        }
        return candle.candleTime().atZone(MOSCOW_ZONE).toLocalDate();
    }

    private static Map<String, Object> baseSessionMetadata(LocalDate tradingDate, TradingSessionPhase phase) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("tradingDate", tradingDate.toString());
        metadata.put("sessionPhase", phase.name());
        return metadata;
    }

    private static Map<String, Object> warmupMetadata(
            LocalDate tradingDate,
            TradingSessionPhase phase,
            int collected,
            int required
    ) {
        Map<String, Object> metadata = baseSessionMetadata(tradingDate, phase);
        metadata.put("warmup", true);
        metadata.put("candlesCollected", collected);
        metadata.put("requiredCandles", required);
        return metadata;
    }

    private static String formatDecimal(BigDecimal value) {
        return value.setScale(EmaCalculator.DISPLAY_SCALE, RoundingMode.HALF_UP).toPlainString();
    }
}
