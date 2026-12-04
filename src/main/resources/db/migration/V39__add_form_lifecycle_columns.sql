-- V39 : colonnes cycle de vie formulaires (A2.4).
ALTER TABLE forms ADD COLUMN IF NOT EXISTS expires_at TIMESTAMPTZ;
ALTER TABLE forms ADD COLUMN IF NOT EXISTS lifecycle_reason TEXT;
