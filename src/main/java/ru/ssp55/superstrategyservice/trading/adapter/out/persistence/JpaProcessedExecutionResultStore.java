package ru.ssp55.superstrategyservice.trading.adapter.out.persistence;

import org.springframework.dao.DataIntegrityViolationException;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.ProcessedExecutionResultEntity;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataProcessedExecutionResultRepository;
import ru.ssp55.superstrategyservice.trading.domain.model.ExecutionResultOutcome;
import ru.ssp55.superstrategyservice.trading.port.out.ProcessedExecutionResultStore;

import java.time.Clock;
import java.util.Objects;

/**
 * PostgreSQL/JPA-реализация {@link ProcessedExecutionResultStore} для устойчивой дедупликации
 * входящих событий {@code strategy.recommendation.result}.
 */
public class JpaProcessedExecutionResultStore implements ProcessedExecutionResultStore {

    private final SpringDataProcessedExecutionResultRepository repository;
    private final Clock clock;

    public JpaProcessedExecutionResultStore(
            SpringDataProcessedExecutionResultRepository repository,
            Clock clock
    ) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public boolean markIfNew(ExecutionResultOutcome outcome) {
        Objects.requireNonNull(outcome, "outcome must not be null");
        if (repository.existsById(outcome.eventId())) {
            return false;
        }
        try {
            repository.saveAndFlush(new ProcessedExecutionResultEntity(
                    outcome.eventId(),
                    outcome.instrument() == null ? "" : outcome.instrument(),
                    outcome.sequenceNumber(),
                    outcome.executionStatus().name(),
                    clock.instant()
            ));
            return true;
        } catch (DataIntegrityViolationException e) {
            return false;
        }
    }
}
