package ru.ssp55.superstrategyservice.persistence.adapter;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SpringDataTradeRecommendationRepository extends JpaRepository<TradeRecommendationEntity, Long> {

    Optional<TradeRecommendationEntity> findByRecommendationId(String recommendationId);

    boolean existsBySourceEventId(String sourceEventId);

    Optional<TradeRecommendationEntity> findBySourceEventId(String sourceEventId);
}
