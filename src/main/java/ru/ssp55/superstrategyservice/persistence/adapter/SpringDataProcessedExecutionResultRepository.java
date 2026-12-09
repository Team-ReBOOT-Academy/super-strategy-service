package ru.ssp55.superstrategyservice.persistence.adapter;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataProcessedExecutionResultRepository extends JpaRepository<ProcessedExecutionResultEntity, String> {
}
