-- V73 : support indicateurs qualitatifs / ratios (M3, lot 5B)
-- Ajout additif : texte qualitatif, numerateur/denominateur ratio, valeur nullable.

ALTER TABLE indicator_realisations
    ADD COLUMN IF NOT EXISTS text_value TEXT,
    ADD COLUMN IF NOT EXISTS numerator NUMERIC(19,4),
    ADD COLUMN IF NOT EXISTS denominator NUMERIC(19,4);

ALTER TABLE indicator_realisations
    ALTER COLUMN value DROP NOT NULL;
