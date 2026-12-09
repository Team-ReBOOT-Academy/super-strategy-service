CREATE TABLE market_candles (
    id BIGSERIAL PRIMARY KEY,
    source_event_id VARCHAR(128) NOT NULL UNIQUE,
    correlation_id VARCHAR(160) NOT NULL,
    run_id VARCHAR(128) NOT NULL,
    ticker VARCHAR(32) NOT NULL,
    figi VARCHAR(64),
    currency VARCHAR(16) NOT NULL,
    lot_size INTEGER NOT NULL,
    timeframe VARCHAR(16) NOT NULL,
    sequence_number BIGINT NOT NULL,
    candle_time TIMESTAMPTZ NOT NULL,
    trading_date DATE,
    session_phase VARCHAR(32) NOT NULL,
    open_price NUMERIC(20, 8) NOT NULL,
    high_price NUMERIC(20, 8) NOT NULL,
    low_price NUMERIC(20, 8) NOT NULL,
    close_price NUMERIC(20, 8) NOT NULL,
    volume BIGINT NOT NULL,
    is_warmup BOOLEAN NOT NULL DEFAULT FALSE,
    occurred_at TIMESTAMPTZ NOT NULL,
    received_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_market_candles_stream_seq
    ON market_candles (run_id, ticker, sequence_number);

CREATE TABLE trade_recommendations (
    id BIGSERIAL PRIMARY KEY,
    event_id VARCHAR(128) NOT NULL UNIQUE,
    recommendation_id VARCHAR(128) NOT NULL UNIQUE,
    source_event_id VARCHAR(128) NOT NULL UNIQUE REFERENCES market_candles (source_event_id),
    correlation_id VARCHAR(160) NOT NULL,
    causation_id VARCHAR(128) NOT NULL,
    run_id VARCHAR(128) NOT NULL,
    instrument VARCHAR(32) NOT NULL,
    sequence_number BIGINT NOT NULL,
    signal VARCHAR(16) NOT NULL,
    confidence DOUBLE PRECISION NOT NULL,
    suggested_quantity INTEGER NOT NULL,
    data_quality VARCHAR(16) NOT NULL,
    reason TEXT NOT NULL,
    processing_time_ms BIGINT NOT NULL,
    metadata_json TEXT NOT NULL,
    published_to_broker BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ
);

CREATE INDEX idx_trade_recommendations_stream_seq
    ON trade_recommendations (run_id, instrument, sequence_number);

CREATE TABLE strategy_stream_states (
    id BIGSERIAL PRIMARY KEY,
    run_id VARCHAR(128) NOT NULL,
    ticker VARCHAR(32) NOT NULL,
    trading_date DATE,
    last_sequence_number BIGINT,
    recent_closes_json TEXT NOT NULL,
    fast_ema NUMERIC(20, 8),
    slow_ema NUMERIC(20, 8),
    prev_fast_ema NUMERIC(20, 8),
    prev_slow_ema NUMERIC(20, 8),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uq_strategy_stream_states_stream UNIQUE (run_id, ticker)
);

CREATE TABLE portfolio_positions (
    instrument VARCHAR(32) PRIMARY KEY,
    position_quantity BIGINT NOT NULL,
    last_sequence_number BIGINT,
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE processed_execution_results (
    event_id VARCHAR(128) PRIMARY KEY,
    instrument VARCHAR(32) NOT NULL,
    sequence_number BIGINT NOT NULL,
    execution_status VARCHAR(32) NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
