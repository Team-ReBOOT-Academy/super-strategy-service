package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "trade_recommendations")
public class TradeRecommendationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "event_id", nullable = false, unique = true, length = 128)
    private String eventId;

    @Column(name = "recommendation_id", nullable = false, unique = true, length = 128)
    private String recommendationId;

    @Column(name = "source_event_id", nullable = false, unique = true, length = 128)
    private String sourceEventId;

    @Column(name = "correlation_id", nullable = false, length = 160)
    private String correlationId;

    @Column(name = "causation_id", nullable = false, length = 128)
    private String causationId;

    @Column(name = "run_id", nullable = false, length = 128)
    private String runId;

    @Column(name = "instrument", nullable = false, length = 32)
    private String instrument;

    @Column(name = "sequence_number", nullable = false)
    private Long sequenceNumber;

    @Column(name = "signal", nullable = false, length = 16)
    private String signal;

    @Column(name = "confidence", nullable = false)
    private Double confidence;

    @Column(name = "suggested_quantity", nullable = false)
    private Integer suggestedQuantity;

    @Column(name = "data_quality", nullable = false, length = 16)
    private String dataQuality;

    @Column(name = "reason", nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Column(name = "processing_time_ms", nullable = false)
    private Long processingTimeMs;

    @Column(name = "metadata_json", nullable = false, columnDefinition = "TEXT")
    private String metadataJson;

    @Column(name = "published_to_broker", nullable = false)
    private boolean publishedToBroker;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    public TradeRecommendationEntity(
            String eventId,
            String recommendationId,
            String sourceEventId,
            String correlationId,
            String causationId,
            String runId,
            String instrument,
            Long sequenceNumber,
            String signal,
            Double confidence,
            Integer suggestedQuantity,
            String dataQuality,
            String reason,
            Long processingTimeMs,
            String metadataJson,
            boolean publishedToBroker,
            Instant createdAt,
            Instant publishedAt
    ) {
        this.eventId = eventId;
        this.recommendationId = recommendationId;
        this.sourceEventId = sourceEventId;
        this.correlationId = correlationId;
        this.causationId = causationId;
        this.runId = runId;
        this.instrument = instrument;
        this.sequenceNumber = sequenceNumber;
        this.signal = signal;
        this.confidence = confidence;
        this.suggestedQuantity = suggestedQuantity;
        this.dataQuality = dataQuality;
        this.reason = reason;
        this.processingTimeMs = processingTimeMs;
        this.metadataJson = metadataJson;
        this.publishedToBroker = publishedToBroker;
        this.createdAt = createdAt;
        this.publishedAt = publishedAt;
    }

    public void markPublished(Instant publishedAt) {
        this.publishedToBroker = true;
        this.publishedAt = publishedAt;
    }
}
