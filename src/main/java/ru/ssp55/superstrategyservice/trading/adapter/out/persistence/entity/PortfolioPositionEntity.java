package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "portfolio_positions")
public class PortfolioPositionEntity {

    @Id
    @Column(name = "instrument", nullable = false, length = 32)
    private String instrument;

    @Column(name = "position_quantity", nullable = false)
    private Long positionQuantity;

    @Column(name = "last_sequence_number")
    private Long lastSequenceNumber;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public PortfolioPositionEntity(String instrument) {
        this.instrument = instrument;
    }

    public void update(long positionQuantity, Long lastSequenceNumber, Instant updatedAt) {
        this.positionQuantity = positionQuantity;
        this.lastSequenceNumber = lastSequenceNumber;
        this.updatedAt = updatedAt;
    }
}
