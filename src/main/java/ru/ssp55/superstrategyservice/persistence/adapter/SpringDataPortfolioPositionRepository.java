package ru.ssp55.superstrategyservice.persistence.adapter;

import org.springframework.data.jpa.repository.JpaRepository;

public interface SpringDataPortfolioPositionRepository extends JpaRepository<PortfolioPositionEntity, String> {
}
