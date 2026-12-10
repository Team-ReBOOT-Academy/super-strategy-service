package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@NoArgsConstructor
@Entity
@Table(
        name = "strategy_stream_states",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_strategy_stream_states_stream",
                columnNames = {"run_id", "ticker"}
        )
)
public class StrategyStreamStateEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "run_id", nullable = false, length = 128)
    private String runId;

    @Column(name = "ticker", nullable = false, length = 32)
    private String ticker;

    @Column(name = "trading_date")
    private LocalDate tradingDate;

    @Column(name = "last_sequence_number")
    private Long lastSequenceNumber;

    @Column(name = "recent_closes_json", nullable = false, columnDefinition = "TEXT")
    private String recentClosesJson;

    @Column(name = "fast_ema", precision = 20, scale = 8)
    private BigDecimal fastEma;

    @Column(name = "slow_ema", precision = 20, scale = 8)
    private BigDecimal slowEma;

    @Column(name = "prev_fast_ema", precision = 20, scale = 8)
    private BigDecimal prevFastEma;

    @Column(name = "prev_slow_ema", precision = 20, scale = 8)
    private BigDecimal prevSlowEma;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public StrategyStreamStateEntity(String runId, String ticker) {
        this.runId = runId;
        this.ticker = ticker;
        this.recentClosesJson = "[]";
        this.updatedAt = Instant.now();
    }

    public void updateState(
            LocalDate tradingDate,
            Long lastSequenceNumber,
            String recentClosesJson,
            BigDecimal fastEma,
            BigDecimal slowEma,
            BigDecimal prevFastEma,
            BigDecimal prevSlowEma,
            Instant updatedAt
    ) {
        this.tradingDate = tradingDate;
        this.lastSequenceNumber = lastSequenceNumber;
        this.recentClosesJson = recentClosesJson;
        this.fastEma = fastEma;
        this.slowEma = slowEma;
        this.prevFastEma = prevFastEma;
        this.prevSlowEma = prevSlowEma;
        this.updatedAt = updatedAt;
    }
}
