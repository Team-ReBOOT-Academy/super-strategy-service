package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity.MarketCandleEntity;

import java.util.Optional;

public interface SpringDataMarketCandleRepository extends JpaRepository<MarketCandleEntity, Long> {

    boolean existsBySourceEventId(String sourceEventId);

    @Query("select max(c.sequenceNumber) from MarketCandleEntity c")
    Optional<Long> findMaxSequenceNumber();
}
