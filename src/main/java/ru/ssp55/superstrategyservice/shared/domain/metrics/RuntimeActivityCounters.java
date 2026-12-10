package ru.ssp55.superstrategyservice.shared.domain.metrics;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Потокобезопасные счётчики активности текущего процесса для сигнала {@code account.service.heartbeat}.
 */
public class RuntimeActivityCounters {

    private final AtomicLong processedCandles = new AtomicLong(0);
    private final AtomicLong publishedRecommendations = new AtomicLong(0);
    private final AtomicReference<Long> lastProcessedSequenceNumber = new AtomicReference<>(null);

    public void recordCandleProcessed(long sequenceNumber) {
        processedCandles.incrementAndGet();
        lastProcessedSequenceNumber.set(sequenceNumber);
    }

    public void recordRecommendationPublished() {
        publishedRecommendations.incrementAndGet();
    }

    public void restoreLastSequenceNumber(Long sequenceNumber) {
        if (sequenceNumber == null) {
            return;
        }
        lastProcessedSequenceNumber.updateAndGet(current ->
                current == null || sequenceNumber > current ? sequenceNumber : current
        );
    }

    public Snapshot snapshot() {
        return new Snapshot(
                processedCandles.get(),
                publishedRecommendations.get(),
                lastProcessedSequenceNumber.get()
        );
    }

    public record Snapshot(
            long processedCandles,
            long publishedRecommendations,
            Long lastProcessedSequenceNumber
    ) {
    }
}
