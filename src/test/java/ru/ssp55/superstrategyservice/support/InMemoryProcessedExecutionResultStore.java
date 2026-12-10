package ru.ssp55.superstrategyservice.support;

import ru.ssp55.superstrategyservice.trading.port.out.ProcessedExecutionResultStore;
import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultOutcome;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Потокобезопасный in-memory дедупликатор {@code eventId} результатов исполнения для модульных тестов.
 */
public class InMemoryProcessedExecutionResultStore implements ProcessedExecutionResultStore {

    private static final int MAX_SEEN_EVENTS = 500;

    private final Deque<String> seenOrder = new ArrayDeque<>();
    private final Set<String> seenEventIds = new HashSet<>();

    @Override
    public synchronized boolean markIfNew(ExecutionResultOutcome outcome) {
        Objects.requireNonNull(outcome, "outcome must not be null");
        if (!seenEventIds.add(outcome.eventId())) {
            return false;
        }
        seenOrder.addLast(outcome.eventId());
        while (seenOrder.size() > MAX_SEEN_EVENTS) {
            seenEventIds.remove(seenOrder.removeFirst());
        }
        return true;
    }
}
