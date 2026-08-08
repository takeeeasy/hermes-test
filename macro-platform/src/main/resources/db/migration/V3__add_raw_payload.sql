-- Add raw_payload JSONB column for raw API response preservation
ALTER TABLE dc_economic_indicators ADD COLUMN raw_payload JSONB;
