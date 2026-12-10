package ru.ssp55.superstrategyservice.trading.domain.policy;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

/**
 * Десятичные расчёты скользящих средних (SMA/EMA) и уверенности сигнала без потери точности.
 */
public final class EmaCalculator {

    public static final int CALC_SCALE = 8;
    public static final int DISPLAY_SCALE = 4;
    private static final BigDecimal TWO = new BigDecimal("2");
    private static final double MIN_CROSSOVER_CONFIDENCE = 0.1;
    private static final double MAX_CONFIDENCE = 1.0;

    private EmaCalculator() {
    }

    public static BigDecimal sma(List<BigDecimal> closes, int period) {
        if (closes == null || closes.size() < period || period <= 0) {
            throw new IllegalArgumentException("Not enough closes for SMA period " + period);
        }
        int start = closes.size() - period;
        BigDecimal sum = BigDecimal.ZERO;
        for (int i = start; i < closes.size(); i++) {
            sum = sum.add(closes.get(i));
        }
        return sum.divide(BigDecimal.valueOf(period), CALC_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal nextEma(BigDecimal close, BigDecimal previousEma, int period) {
        if (close == null || previousEma == null || period <= 0) {
            throw new IllegalArgumentException("Invalid EMA inputs");
        }
        BigDecimal alpha = TWO.divide(BigDecimal.valueOf(period + 1L), CALC_SCALE, RoundingMode.HALF_UP);
        BigDecimal oneMinusAlpha = BigDecimal.ONE.subtract(alpha);
        return alpha.multiply(close)
                .add(oneMinusAlpha.multiply(previousEma))
                .setScale(CALC_SCALE, RoundingMode.HALF_UP);
    }

    public static double confidence(BigDecimal fastEma, BigDecimal slowEma, double scale) {
        if (fastEma == null || slowEma == null || slowEma.compareTo(BigDecimal.ZERO) <= 0) {
            return MIN_CROSSOVER_CONFIDENCE;
        }
        BigDecimal diff = fastEma.subtract(slowEma).abs();
        double relativeSpread = diff.divide(slowEma, CALC_SCALE, RoundingMode.HALF_UP).doubleValue();
        double raw = relativeSpread * scale;
        double clamped = Math.max(MIN_CROSSOVER_CONFIDENCE, Math.min(MAX_CONFIDENCE, raw));
        return BigDecimal.valueOf(clamped).setScale(4, RoundingMode.HALF_UP).doubleValue();
    }
}
