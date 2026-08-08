-- Market Data context: dashboard indicator master, series, latest cache
CREATE TABLE mkt_indicators (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(64) UNIQUE NOT NULL,
    name VARCHAR(200) NOT NULL,
    group_code VARCHAR(32) NOT NULL,
    unit VARCHAR(32) NOT NULL,
    source_code VARCHAR(32),
    series_ref VARCHAR(64),
    is_derived BOOLEAN NOT NULL DEFAULT false,
    base_series_codes TEXT,
    description TEXT,
    display_order INTEGER NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT true,
    metadata TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_mkt_indicators_group ON mkt_indicators(group_code, display_order);

CREATE TABLE mkt_indicator_series (
    id BIGSERIAL PRIMARY KEY,
    indicator_code VARCHAR(64) NOT NULL,
    observed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    value NUMERIC(18,6) NOT NULL,
    prev_value NUMERIC(18,6),
    change NUMERIC(18,6),
    change_pct NUMERIC(18,6),
    source_code VARCHAR(32),
    metadata TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE UNIQUE INDEX uk_mkt_indicator_series ON mkt_indicator_series(indicator_code, observed_at);
CREATE INDEX idx_mkt_indicator_series_range ON mkt_indicator_series(indicator_code, observed_at DESC);

CREATE TABLE mkt_indicator_latest (
    id BIGSERIAL PRIMARY KEY,
    indicator_code VARCHAR(64) UNIQUE NOT NULL,
    latest_value NUMERIC(18,6) NOT NULL,
    latest_observed_at TIMESTAMP WITH TIME ZONE NOT NULL,
    prev_value NUMERIC(18,6),
    change NUMERIC(18,6),
    change_pct NUMERIC(18,6),
    change_1m NUMERIC(18,6),
    change_3m NUMERIC(18,6),
    change_6m NUMERIC(18,6),
    change_1y NUMERIC(18,6),
    change_5y NUMERIC(18,6),
    snapshot_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now(),
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);
CREATE INDEX idx_mkt_indicator_latest_group ON mkt_indicator_latest(latest_observed_at DESC);

-- Seed indicator master (market data context)
INSERT INTO mkt_indicators (code, name, group_code, unit, source_code, series_ref, is_derived, base_series_codes, description, display_order) VALUES

    ('SPREAD_10Y_2Y', '미국 10Y-2Y 금리차', 'RATE_MONEY', 'PERCENT', 'FRED', 'DGS10-DGS2', true, '["DGS10","DGS2"]', '미국 10년물과 2년물 국채금리 차이', 1),
    ('DXY', 'Dollar Index', 'FX_COMMODITY', 'INDEX', 'MARKET', 'DXY', false, NULL, '미국 달러화 가치 지수', 1),
    ('WTI', 'WTI 유가', 'FX_COMMODITY', 'USD', 'MARKET', 'WTI', false, NULL, '미국 서부텍사스중질유 현물 가격', 2),
    ('GOLD', '금', 'FX_COMMODITY', 'USD', 'MARKET', 'GOLD', false, NULL, '국제 금 가격 (런던 금 고정)', 3),
    ('CPI', '미국 소비자물가지수 (전년동월비)', 'MACRO', 'PCT_CHG', 'FRED', 'CPIAUCSL', false, NULL, '미국 소비자물가지수 전년동월비', 1);

-- Seed indicator series (monthly points)
INSERT INTO mkt_indicator_series (indicator_code, observed_at, value, prev_value, change, change_pct, source_code) VALUES
    ('SPREAD_10Y_2Y', '2025-08-01T00:00:00Z', 0.45, NULL, NULL, NULL, 'FRED'),
    ('SPREAD_10Y_2Y', '2025-09-01T00:00:00Z', 0.42, -0.03, -0.03, -6.67, 'FRED'),
    ('SPREAD_10Y_2Y', '2025-10-01T00:00:00Z', 0.38, -0.04, -0.04, -9.52, 'FRED'),
    ('SPREAD_10Y_2Y', '2025-11-01T00:00:00Z', 0.35, -0.03, -0.03, -7.89, 'FRED'),
    ('SPREAD_10Y_2Y', '2025-12-01T00:00:00Z', 0.30, -0.05, -0.05, -14.29, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-01-01T00:00:00Z', 0.26, -0.04, -0.04, -13.33, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-02-01T00:00:00Z', 0.24, -0.02, -0.02, -7.69, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-03-01T00:00:00Z', 0.22, -0.02, -0.02, -8.33, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-04-01T00:00:00Z', 0.20, -0.02, -0.02, -9.09, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-05-01T00:00:00Z', 0.18, -0.02, -0.02, -10.00, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-06-01T00:00:00Z', 0.16, -0.02, -0.02, -11.11, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-07-01T00:00:00Z', 0.15, -0.01, -0.01, -6.25, 'FRED'),
    ('SPREAD_10Y_2Y', '2026-08-01T00:00:00Z', 0.19, 0.04, 0.04, 26.67, 'FRED'),
    ('DXY', '2025-08-01T00:00:00Z', 101.5, NULL, NULL, NULL, 'MARKET'),
    ('DXY', '2025-09-01T00:00:00Z', 102.0, 0.5, 0.5, 0.49, 'MARKET'),
    ('DXY', '2025-10-01T00:00:00Z', 102.8, 0.8, 0.8, 0.78, 'MARKET'),
    ('DXY', '2025-11-01T00:00:00Z', 103.5, 0.7, 0.7, 0.68, 'MARKET'),
    ('DXY', '2025-12-01T00:00:00Z', 104.0, 0.5, 0.5, 0.48, 'MARKET'),
    ('DXY', '2026-01-01T00:00:00Z', 103.8, -0.2, -0.2, -0.19, 'MARKET'),
    ('DXY', '2026-02-01T00:00:00Z', 103.2, -0.6, -0.6, -0.58, 'MARKET'),
    ('DXY', '2026-03-01T00:00:00Z', 103.0, -0.2, -0.2, -0.19, 'MARKET'),
    ('DXY', '2026-04-01T00:00:00Z', 102.5, -0.5, -0.5, -0.49, 'MARKET'),
    ('DXY', '2026-05-01T00:00:00Z', 103.1, 0.6, 0.6, 0.59, 'MARKET'),
    ('DXY', '2026-06-01T00:00:00Z', 103.9, 0.8, 0.8, 0.78, 'MARKET'),
    ('DXY', '2026-07-01T00:00:00Z', 104.5, 0.6, 0.6, 0.58, 'MARKET'),
    ('DXY', '2026-08-01T00:00:00Z', 104.09, -0.41, -0.41, -0.39, 'MARKET'),
    ('WTI', '2025-08-01T00:00:00Z', 76.5, NULL, NULL, NULL, 'MARKET'),
    ('WTI', '2025-09-01T00:00:00Z', 74.8, -1.7, -1.7, -2.22, 'MARKET'),
    ('WTI', '2025-10-01T00:00:00Z', 72.4, -2.4, -2.4, -3.21, 'MARKET'),
    ('WTI', '2025-11-01T00:00:00Z', 71.2, -1.2, -1.2, -1.66, 'MARKET'),
    ('WTI', '2025-12-01T00:00:00Z', 70.6, -0.6, -0.6, -0.84, 'MARKET'),
    ('WTI', '2026-01-01T00:00:00Z', 73.0, 2.4, 2.4, 3.40, 'MARKET'),
    ('WTI', '2026-02-01T00:00:00Z', 74.5, 1.5, 1.5, 2.05, 'MARKET'),
    ('WTI', '2026-03-01T00:00:00Z', 75.8, 1.3, 1.3, 1.74, 'MARKET'),
    ('WTI', '2026-04-01T00:00:00Z', 77.2, 1.4, 1.4, 1.85, 'MARKET'),
    ('WTI', '2026-05-01T00:00:00Z', 76.9, -0.3, -0.3, -0.39, 'MARKET'),
    ('WTI', '2026-06-01T00:00:00Z', 78.5, 1.6, 1.6, 2.08, 'MARKET'),
    ('WTI', '2026-07-01T00:00:00Z', 77.95, -0.55, -0.55, -0.70, 'MARKET'),
    ('WTI', '2026-08-01T00:00:00Z', 78.42, 0.47, 0.47, 0.60, 'MARKET'),
    ('GOLD', '2025-08-01T00:00:00Z', 2450.0, NULL, NULL, NULL, 'MARKET'),
    ('GOLD', '2025-09-01T00:00:00Z', 2500.0, 50, 50, 2.04, 'MARKET'),
    ('GOLD', '2025-10-01T00:00:00Z', 2550.0, 50, 50, 2.00, 'MARKET'),
    ('GOLD', '2025-11-01T00:00:00Z', 2520.0, -30, -30, -1.18, 'MARKET'),
    ('GOLD', '2025-12-01T00:00:00Z', 2600.0, 80, 80, 3.17, 'MARKET'),
    ('GOLD', '2026-01-01T00:00:00Z', 2580.0, -20, -20, -0.77, 'MARKET'),
    ('GOLD', '2026-02-01T00:00:00Z', 2620.0, 40, 40, 1.55, 'MARKET'),
    ('GOLD', '2026-03-01T00:00:00Z', 2650.0, 30, 30, 1.15, 'MARKET'),
    ('GOLD', '2026-04-01T00:00:00Z', 2680.0, 30, 30, 1.13, 'MARKET'),
    ('GOLD', '2026-05-01T00:00:00Z', 2700.0, 20, 20, 0.75, 'MARKET'),
    ('GOLD', '2026-06-01T00:00:00Z', 2740.0, 40, 40, 1.48, 'MARKET'),
    ('GOLD', '2026-07-01T00:00:00Z', 2780.0, 40, 40, 1.46, 'MARKET'),
    ('GOLD', '2026-08-01T00:00:00Z', 2750.0, -30, -30, -1.08, 'MARKET'),
    ('CPI', '2025-08-01T00:00:00Z', 3.5, NULL, NULL, NULL, 'FRED'),
    ('CPI', '2025-09-01T00:00:00Z', 3.4, -0.1, -0.1, -2.86, 'FRED'),
    ('CPI', '2025-10-01T00:00:00Z', 3.3, -0.1, -0.1, -2.94, 'FRED'),
    ('CPI', '2025-11-01T00:00:00Z', 3.2, -0.1, -0.1, -3.03, 'FRED'),
    ('CPI', '2025-12-01T00:00:00Z', 3.4, 0.2, 0.2, 6.25, 'FRED'),
    ('CPI', '2026-01-01T00:00:00Z', 3.3, -0.1, -0.1, -2.94, 'FRED'),
    ('CPI', '2026-02-01T00:00:00Z', 3.1, -0.2, -0.2, -6.06, 'FRED'),
    ('CPI', '2026-03-01T00:00:00Z', 3.0, -0.1, -0.1, -3.23, 'FRED'),
    ('CPI', '2026-04-01T00:00:00Z', 3.2, 0.2, 0.2, 6.67, 'FRED'),
    ('CPI', '2026-05-01T00:00:00Z', 3.3, 0.1, 0.1, 3.12, 'FRED'),
    ('CPI', '2026-06-01T00:00:00Z', 3.2, -0.1, -0.1, -3.03, 'FRED'),
    ('CPI', '2026-07-01T00:00:00Z', 3.1, -0.1, -0.1, -3.12, 'FRED'),
    ('CPI', '2026-08-01T00:00:00Z', 3.0, -0.1, -0.1, -3.23, 'FRED');

-- Seed indicator latest cache
INSERT INTO mkt_indicator_latest (indicator_code, latest_value, latest_observed_at, prev_value, change, change_pct, change_1m, change_3m, change_6m, change_1y) VALUES
    ('SPREAD_10Y_2Y', 0.19, '2026-08-01T00:00:00Z', 0.15, 0.04, 26.67, 26.67, 5.56, -20.83, -57.78),
    ('DXY', 104.09, '2026-08-01T00:00:00Z', 104.5, -0.41, -0.39, -0.39, 0.96, 0.86, 2.55),
    ('WTI', 78.42, '2026-08-01T00:00:00Z', 77.95, 0.47, 0.60, 0.60, 1.98, 5.26, 2.51),
    ('GOLD', 2750.0, '2026-08-01T00:00:00Z', 2780.0, -30.0, -1.08, -1.08, 1.85, 4.96, 12.24),
    ('CPI', 3.0, '2026-08-01T00:00:00Z', 3.1, -0.1, -3.23, -3.23, -9.09, -3.23, -14.29);

