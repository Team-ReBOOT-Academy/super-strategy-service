package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.ProcessedExecutionResultEntity;

public interface SpringDataProcessedExecutionResultRepository extends JpaRepository<ProcessedExecutionResultEntity, String> {
}
