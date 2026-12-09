package ru.ssp55.superstrategyservice.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.ssp55.superstrategyservice.adapter.out.persistence.entity.TradeRecommendationEntity;

import java.util.Optional;

public interface SpringDataTradeRecommendationRepository extends JpaRepository<TradeRecommendationEntity, Long> {

    Optional<TradeRecommendationEntity> findByRecommendationId(String recommendationId);

    boolean existsBySourceEventId(String sourceEventId);

    Optional<TradeRecommendationEntity> findBySourceEventId(String sourceEventId);
}
