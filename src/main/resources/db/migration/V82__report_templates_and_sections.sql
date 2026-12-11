-- V82: report templates and structured sections (additive)

CREATE TABLE IF NOT EXISTS report_templates (
    id UUID PRIMARY KEY,
    code VARCHAR(80) NOT NULL UNIQUE,
    name VARCHAR(255) NOT NULL,
    report_type VARCHAR(80) NOT NULL,
    description TEXT,
    sections JSONB NOT NULL DEFAULT '[]'::jsonb,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_report_templates_type_active ON report_templates (report_type, active);

ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS template_code VARCHAR(80);
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS sections JSONB NOT NULL DEFAULT '[]'::jsonb;

INSERT INTO report_templates (id, code, name, report_type, description, sections, active)
VALUES
  ('00000000-0000-0000-0000-0000000000a1', 'PROJECT_SUMMARY', 'Synth?se projet', 'PROJECT', 'Rapport synth?tique de suivi projet', '["CONTEXTE","ACTIVITES","BUDGET","INDICATEURS","RISQUES","DECISIONS"]'::jsonb, TRUE),
  ('00000000-0000-0000-0000-0000000000a2', 'DONOR_REPORT', 'Rapport bailleur', 'PROJECT', 'Rapport structur? pour bailleur', '["RESUME","REALISATIONS","BUDGET","INDICATEURS","RISQUES","PROCHAINES_ETAPES"]'::jsonb, TRUE),
  ('00000000-0000-0000-0000-0000000000a3', 'INDICATOR_PROGRESS', 'Suivi indicateurs', 'INDICATORS', 'Rapport de progression des indicateurs', '["PERIODE","INDICATEURS","ECARTS","COMMENTAIRES"]'::jsonb, TRUE)
ON CONFLICT (code) DO NOTHING;
