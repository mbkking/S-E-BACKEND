-- V64 : finalisation du module M9 (risques, evaluations, mesures, suivi, residuel).
--
-- Migration strictement additive : V32/V33 restent inchangees. Les nouvelles
-- colonnes sont nullables ou pourvues d'un defaut compatible avec les donnees
-- existantes. Les contraintes portent uniquement sur les nouvelles valeurs
-- autorisees par le module finalise.

-- 1. Risques : origine, zone, date d'identification, revue, cloture, residuel, version.
ALTER TABLE risks ADD COLUMN IF NOT EXISTS origin VARCHAR(40);
ALTER TABLE risks ADD COLUMN IF NOT EXISTS zone_id UUID;
ALTER TABLE risks ADD COLUMN IF NOT EXISTS identified_at TIMESTAMPTZ;
ALTER TABLE risks ADD COLUMN IF NOT EXISTS reviewed_at TIMESTAMPTZ;
ALTER TABLE risks ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ;
ALTER TABLE risks ADD COLUMN IF NOT EXISTS residual_probability INT;
ALTER TABLE risks ADD COLUMN IF NOT EXISTS residual_impact INT;
ALTER TABLE risks ADD COLUMN IF NOT EXISTS residual_criticality INT;
ALTER TABLE risks ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE risks DROP CONSTRAINT IF EXISTS fk_risks_zone;
ALTER TABLE risks ADD CONSTRAINT fk_risks_zone FOREIGN KEY (zone_id) REFERENCES project_zones(id) ON DELETE SET NULL;

ALTER TABLE risks DROP CONSTRAINT IF EXISTS ck_risks_origin;
ALTER TABLE risks ADD CONSTRAINT ck_risks_origin CHECK (origin IS NULL OR origin IN ('NATURAL','EXTERNAL','REGULATORY','CONTINGENCY','OTHER'));

ALTER TABLE risks DROP CONSTRAINT IF EXISTS ck_risks_residual_probability;
ALTER TABLE risks ADD CONSTRAINT ck_risks_residual_probability CHECK (residual_probability IS NULL OR (residual_probability BETWEEN 1 AND 5));

ALTER TABLE risks DROP CONSTRAINT IF EXISTS ck_risks_residual_impact;
ALTER TABLE risks ADD CONSTRAINT ck_risks_residual_impact CHECK (residual_impact IS NULL OR (residual_impact BETWEEN 1 AND 5));

ALTER TABLE risks DROP CONSTRAINT IF EXISTS ck_risks_version;
ALTER TABLE risks ADD CONSTRAINT ck_risks_version CHECK (version >= 0);

-- 2. Evaluations : type, criticite precedente, prochaine revue.
ALTER TABLE risk_assessments ADD COLUMN IF NOT EXISTS type VARCHAR(30) NOT NULL DEFAULT 'INITIAL';
ALTER TABLE risk_assessments ADD COLUMN IF NOT EXISTS previous_criticality INT;
ALTER TABLE risk_assessments ADD COLUMN IF NOT EXISTS next_review_at TIMESTAMPTZ;

ALTER TABLE risk_assessments DROP CONSTRAINT IF EXISTS ck_risk_assessments_type;
ALTER TABLE risk_assessments ADD CONSTRAINT ck_risk_assessments_type CHECK (type IN ('INITIAL','REASSESSMENT','RESIDUAL'));

-- 3. Mesures : budget, progression, resultat, verification.
ALTER TABLE risk_mitigations ADD COLUMN IF NOT EXISTS budget_amount DECIMAL(19,2);
ALTER TABLE risk_mitigations ADD COLUMN IF NOT EXISTS progress INT NOT NULL DEFAULT 0;
ALTER TABLE risk_mitigations ADD COLUMN IF NOT EXISTS outcome VARCHAR(30);
ALTER TABLE risk_mitigations ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ;
ALTER TABLE risk_mitigations ADD COLUMN IF NOT EXISTS verified_by UUID;

ALTER TABLE risk_mitigations DROP CONSTRAINT IF EXISTS ck_risks_mitigations_progress;
ALTER TABLE risk_mitigations ADD CONSTRAINT ck_risks_mitigations_progress CHECK (progress BETWEEN 0 AND 100);

ALTER TABLE risk_mitigations DROP CONSTRAINT IF EXISTS ck_risks_mitigations_outcome;
ALTER TABLE risk_mitigations ADD CONSTRAINT ck_risks_mitigations_outcome CHECK (outcome IS NULL OR outcome IN ('PENDING','SUCCESS','FAILED','NOT_APPLICABLE'));

ALTER TABLE risk_mitigations DROP CONSTRAINT IF EXISTS fk_risks_mitigations_verified_by;
ALTER TABLE risk_mitigations ADD CONSTRAINT fk_risks_mitigations_verified_by FOREIGN KEY (verified_by) REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE risk_mitigation_updates ADD COLUMN IF NOT EXISTS progress INT;
ALTER TABLE risk_mitigation_updates DROP CONSTRAINT IF EXISTS ck_risk_mitigation_updates_progress;
ALTER TABLE risk_mitigation_updates ADD CONSTRAINT ck_risk_mitigation_updates_progress CHECK (progress IS NULL OR (progress BETWEEN 0 AND 100));

-- 4. Historique append-only des risques, evaluations, mesures et suivis.
CREATE TABLE IF NOT EXISTS risk_history (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    subject_type VARCHAR(30) NOT NULL,
    subject_id UUID NOT NULL,
    action VARCHAR(60) NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    actor_id UUID,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_risk_history_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_risk_history_actor FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_risk_history_subject CHECK (subject_type IN ('RISK','ASSESSMENT','MITIGATION','MITIGATION_UPDATE'))
);

-- 5. Index de lecture, de perimetre et de suivi.
CREATE INDEX IF NOT EXISTS idx_risks_zone ON risks(zone_id);
CREATE INDEX IF NOT EXISTS idx_risks_residual_criticality ON risks(residual_criticality);
CREATE INDEX IF NOT EXISTS idx_risks_identified_at ON risks(identified_at);
CREATE INDEX IF NOT EXISTS idx_risks_version ON risks(version);
CREATE INDEX IF NOT EXISTS idx_risk_assessments_type ON risk_assessments(type);
CREATE INDEX IF NOT EXISTS idx_risk_assessments_next_review ON risk_assessments(next_review_at);
CREATE INDEX IF NOT EXISTS idx_risk_mitigations_budget ON risk_mitigations(budget_amount);
CREATE INDEX IF NOT EXISTS idx_risk_mitigations_progress ON risk_mitigations(progress);
CREATE INDEX IF NOT EXISTS idx_risk_mitigation_updates_progress ON risk_mitigation_updates(progress);
CREATE INDEX IF NOT EXISTS idx_risk_history_subject ON risk_history(subject_type, subject_id, occurred_at);
CREATE INDEX IF NOT EXISTS idx_risk_history_org ON risk_history(organization_id, occurred_at);

-- 6. Historique append-only : aucune modification ni suppression applicative.
CREATE OR REPLACE FUNCTION prevent_risk_history_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'risk_history est append-only';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_risk_history_no_update ON risk_history;
CREATE TRIGGER trg_risk_history_no_update
    BEFORE UPDATE ON risk_history
    FOR EACH ROW EXECUTE FUNCTION prevent_risk_history_mutation();

DROP TRIGGER IF EXISTS trg_risk_history_no_delete ON risk_history;
CREATE TRIGGER trg_risk_history_no_delete
    BEFORE DELETE ON risk_history
    FOR EACH ROW EXECUTE FUNCTION prevent_risk_history_mutation();
