package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.PortfolioPositionEntity;

public interface SpringDataPortfolioPositionRepository extends JpaRepository<PortfolioPositionEntity, String> {
}
