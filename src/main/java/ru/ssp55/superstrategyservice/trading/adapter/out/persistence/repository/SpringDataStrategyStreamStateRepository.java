package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.StrategyStreamStateEntity;

import java.util.Optional;

public interface SpringDataStrategyStreamStateRepository extends JpaRepository<StrategyStreamStateEntity, Long> {

    Optional<StrategyStreamStateEntity> findByRunIdAndTicker(String runId, String ticker);
}
