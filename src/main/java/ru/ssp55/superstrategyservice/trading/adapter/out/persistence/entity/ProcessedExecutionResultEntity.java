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
@Table(name = "processed_execution_results")
public class ProcessedExecutionResultEntity {

    @Id
    @Column(name = "event_id", nullable = false, length = 128)
    private String eventId;

    @Column(name = "instrument", nullable = false, length = 32)
    private String instrument;

    @Column(name = "sequence_number", nullable = false)
    private Long sequenceNumber;

    @Column(name = "execution_status", nullable = false, length = 32)
    private String executionStatus;

    @Column(name = "processed_at", nullable = false)
    private Instant processedAt;

    public ProcessedExecutionResultEntity(
            String eventId,
            String instrument,
            Long sequenceNumber,
            String executionStatus,
            Instant processedAt
    ) {
        this.eventId = eventId;
        this.instrument = instrument;
        this.sequenceNumber = sequenceNumber;
        this.executionStatus = executionStatus;
        this.processedAt = processedAt;
    }
}
