package ru.ssp55.superstrategyservice.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssp55.superstrategyservice.adapter.out.persistence.entity.PortfolioPositionEntity;

public interface SpringDataPortfolioPositionRepository extends JpaRepository<PortfolioPositionEntity, String> {
}
