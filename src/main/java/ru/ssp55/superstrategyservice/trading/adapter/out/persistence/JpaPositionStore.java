package ru.ssp55.superstrategyservice.trading.adapter.out.persistence;

import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.PortfolioPositionEntity;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository.SpringDataPortfolioPositionRepository;
import ru.ssp55.superstrategyservice.trading.domain.model.PositionSnapshot;
import ru.ssp55.superstrategyservice.trading.port.out.PositionStore;

import java.time.Clock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * PostgreSQL/JPA-реализация {@link PositionStore} для подтверждённых позиций по тикерам.
 */
public class JpaPositionStore implements PositionStore {

    private final SpringDataPortfolioPositionRepository repository;
    private final Clock clock;

    public JpaPositionStore(SpringDataPortfolioPositionRepository repository, Clock clock) {
        this.repository = Objects.requireNonNull(repository, "repository must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
    }

    @Override
    public Optional<PositionSnapshot> findByInstrument(String instrument) {
        if (instrument == null || instrument.isBlank()) {
            return Optional.empty();
        }
        return repository.findById(instrument.trim())
                .map(JpaPositionStore::toDomain);
    }

    @Override
    public List<PositionSnapshot> findAll() {
        return repository.findAll().stream()
                .map(JpaPositionStore::toDomain)
                .toList();
    }

    @Override
    public void save(PositionSnapshot position) {
        Objects.requireNonNull(position, "position must not be null");
        PortfolioPositionEntity entity = repository.findById(position.instrument())
                .orElseGet(() -> new PortfolioPositionEntity(position.instrument()));
        entity.update(position.positionQuantity(), position.lastSequenceNumber(), clock.instant());
        repository.saveAndFlush(entity);
    }

    private static PositionSnapshot toDomain(PortfolioPositionEntity entity) {
        return new PositionSnapshot(
                entity.getInstrument(),
                entity.getPositionQuantity(),
                entity.getLastSequenceNumber()
        );
    }
}
