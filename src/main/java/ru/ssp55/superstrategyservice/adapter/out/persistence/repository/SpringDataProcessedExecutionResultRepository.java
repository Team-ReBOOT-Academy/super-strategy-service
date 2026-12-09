package ru.ssp55.superstrategyservice.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssp55.superstrategyservice.adapter.out.persistence.entity.ProcessedExecutionResultEntity;

public interface SpringDataProcessedExecutionResultRepository extends JpaRepository<ProcessedExecutionResultEntity, String> {
}
