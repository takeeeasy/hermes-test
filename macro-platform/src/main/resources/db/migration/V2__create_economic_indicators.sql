-- Data Collection context: FRED economic indicators
CREATE TABLE dc_economic_indicators (
    id BIGSERIAL PRIMARY KEY,
    series_id VARCHAR(50) NOT NULL,
    title VARCHAR(500),
    value NUMERIC(20,6) NOT NULL,
    observation_date DATE NOT NULL,
    frequency VARCHAR(20),
    units VARCHAR(50),
    seasonally_adjusted BOOLEAN DEFAULT FALSE,
    source VARCHAR(20) NOT NULL DEFAULT 'FRED',
    collected_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (series_id, observation_date)
);

CREATE INDEX idx_dc_economic_indicators_observation_date
    ON dc_economic_indicators (observation_date);
