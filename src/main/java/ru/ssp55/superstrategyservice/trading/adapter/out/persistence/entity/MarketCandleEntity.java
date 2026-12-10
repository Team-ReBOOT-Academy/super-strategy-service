package ru.ssp55.superstrategyservice.trading.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

@Getter
@NoArgsConstructor
@Entity
@Table(name = "market_candles")
public class MarketCandleEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_event_id", nullable = false, unique = true, length = 128)
    private String sourceEventId;

    @Column(name = "correlation_id", nullable = false, length = 160)
    private String correlationId;

    @Column(name = "run_id", nullable = false, length = 128)
    private String runId;

    @Column(name = "ticker", nullable = false, length = 32)
    private String ticker;

    @Column(name = "figi", length = 64)
    private String figi;

    @Column(name = "currency", nullable = false, length = 16)
    private String currency;

    @Column(name = "lot_size", nullable = false)
    private Integer lotSize;

    @Column(name = "timeframe", nullable = false, length = 16)
    private String timeframe;

    @Column(name = "sequence_number", nullable = false)
    private Long sequenceNumber;

    @Column(name = "candle_time", nullable = false)
    private Instant candleTime;

    @Column(name = "trading_date")
    private LocalDate tradingDate;

    @Column(name = "session_phase", nullable = false, length = 32)
    private String sessionPhase;

    @Column(name = "open_price", nullable = false, precision = 20, scale = 8)
    private BigDecimal openPrice;

    @Column(name = "high_price", nullable = false, precision = 20, scale = 8)
    private BigDecimal highPrice;

    @Column(name = "low_price", nullable = false, precision = 20, scale = 8)
    private BigDecimal lowPrice;

    @Column(name = "close_price", nullable = false, precision = 20, scale = 8)
    private BigDecimal closePrice;

    @Column(name = "volume", nullable = false)
    private Long volume;

    @Column(name = "is_warmup", nullable = false)
    private boolean warmup;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    public MarketCandleEntity(
            String sourceEventId,
            String correlationId,
            String runId,
            String ticker,
            String figi,
            String currency,
            Integer lotSize,
            String timeframe,
            Long sequenceNumber,
            Instant candleTime,
            LocalDate tradingDate,
            String sessionPhase,
            BigDecimal openPrice,
            BigDecimal highPrice,
            BigDecimal lowPrice,
            BigDecimal closePrice,
            Long volume,
            boolean warmup,
            Instant occurredAt,
            Instant receivedAt
    ) {
        this.sourceEventId = sourceEventId;
        this.correlationId = correlationId;
        this.runId = runId;
        this.ticker = ticker;
        this.figi = figi;
        this.currency = currency;
        this.lotSize = lotSize;
        this.timeframe = timeframe;
        this.sequenceNumber = sequenceNumber;
        this.candleTime = candleTime;
        this.tradingDate = tradingDate;
        this.sessionPhase = sessionPhase;
        this.openPrice = openPrice;
        this.highPrice = highPrice;
        this.lowPrice = lowPrice;
        this.closePrice = closePrice;
        this.volume = volume;
        this.warmup = warmup;
        this.occurredAt = occurredAt;
        this.receivedAt = receivedAt;
    }
}
