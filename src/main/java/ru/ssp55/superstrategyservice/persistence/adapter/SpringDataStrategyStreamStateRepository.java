package ru.ssp55.superstrategyservice.persistence.adapter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataStrategyStreamStateRepository extends JpaRepository<StrategyStreamStateEntity, Long> {

    Optional<StrategyStreamStateEntity> findByRunIdAndTicker(String runId, String ticker);
}
