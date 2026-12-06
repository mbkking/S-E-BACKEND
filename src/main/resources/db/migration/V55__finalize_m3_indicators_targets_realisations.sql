-- V55 : finalisation du module M3 (indicateurs, cibles et realisations).
--
-- Migration additive : les donnees existantes sont conservees. Les indicateurs
-- existants deviennent ACTIVE/INACTIVE selon leur ancien booleen active, les
-- cibles et realisations existantes restent inchangees.

-- 1. Indicateur : metadonnees complementaires, statut, historique de formule ---
ALTER TABLE indicators ADD COLUMN IF NOT EXISTS indicator_type VARCHAR(30);
ALTER TABLE indicators ADD COLUMN IF NOT EXISTS means_of_verification VARCHAR(500);
ALTER TABLE indicators ADD COLUMN IF NOT EXISTS manager_id UUID;
ALTER TABLE indicators ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE indicators ADD COLUMN IF NOT EXISTS baseline_date DATE;
ALTER TABLE indicators ADD COLUMN IF NOT EXISTS calculation_version INTEGER NOT NULL DEFAULT 1;

ALTER TABLE indicators DROP CONSTRAINT IF EXISTS fk_indicators_manager;
ALTER TABLE indicators
    ADD CONSTRAINT fk_indicators_manager FOREIGN KEY (manager_id) REFERENCES users (id) ON DELETE SET NULL;

ALTER TABLE indicators DROP CONSTRAINT IF EXISTS ck_indicators_status;
ALTER TABLE indicators
    ADD CONSTRAINT ck_indicators_status CHECK (status IN ('ACTIVE','INACTIVE','ARCHIVED'));

ALTER TABLE indicators DROP CONSTRAINT IF EXISTS ck_indicators_calculation_version;
ALTER TABLE indicators
    ADD CONSTRAINT ck_indicators_calculation_version CHECK (calculation_version >= 1);

UPDATE indicators
SET status = CASE WHEN active THEN 'ACTIVE' ELSE 'INACTIVE' END
WHERE status IS NULL OR status = 'ACTIVE';

CREATE INDEX IF NOT EXISTS idx_indicators_manager ON indicators (manager_id);
CREATE INDEX IF NOT EXISTS idx_indicators_status ON indicators (status);

-- 2. Cibles : desagregation optionnelle --------------------------------------
ALTER TABLE indicator_targets ADD COLUMN IF NOT EXISTS disaggregation_id UUID;
ALTER TABLE indicator_targets ADD COLUMN IF NOT EXISTS disaggregation_value VARCHAR(100);

ALTER TABLE indicator_targets DROP CONSTRAINT IF EXISTS fk_indicator_targets_disaggregation;
ALTER TABLE indicator_targets
    ADD CONSTRAINT fk_indicator_targets_disaggregation FOREIGN KEY (disaggregation_id)
        REFERENCES indicator_disaggregations (id) ON DELETE SET NULL;

CREATE INDEX IF NOT EXISTS idx_indicator_targets_disaggregation
    ON indicator_targets (disaggregation_id);

-- 3. Realisations : justificatif, desagregation et tracabilite du workflow -----
ALTER TABLE indicator_realisations ADD COLUMN IF NOT EXISTS justification TEXT;
ALTER TABLE indicator_realisations ADD COLUMN IF NOT EXISTS disaggregation_id UUID;
ALTER TABLE indicator_realisations ADD COLUMN IF NOT EXISTS disaggregation_value VARCHAR(100);
ALTER TABLE indicator_realisations ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMPTZ;
ALTER TABLE indicator_realisations ADD COLUMN IF NOT EXISTS validated_at TIMESTAMPTZ;
ALTER TABLE indicator_realisations ADD COLUMN IF NOT EXISTS rejected_at TIMESTAMPTZ;

ALTER TABLE indicator_realisations DROP CONSTRAINT IF EXISTS fk_indicator_realisations_disaggregation;
ALTER TABLE indicator_realisations
    ADD CONSTRAINT fk_indicator_realisations_disaggregation FOREIGN KEY (disaggregation_id)
        REFERENCES indicator_disaggregations (id) ON DELETE SET NULL;

UPDATE indicator_realisations
SET submitted_at = created_at
WHERE submitted_at IS NULL;

UPDATE indicator_realisations
SET validated_at = updated_at
WHERE status = 'VALIDATED' AND validated_at IS NULL;

UPDATE indicator_realisations
SET rejected_at = updated_at
WHERE status = 'REJECTED' AND rejected_at IS NULL;

CREATE INDEX IF NOT EXISTS idx_indicator_realisations_status
    ON indicator_realisations (indicator_id, status);
CREATE INDEX IF NOT EXISTS idx_indicator_realisations_period
    ON indicator_realisations (indicator_id, period_start, period_end);
CREATE INDEX IF NOT EXISTS idx_indicator_realisations_disaggregation
    ON indicator_realisations (disaggregation_id);

-- 4. Historique append-only des indicateurs ----------------------------------
CREATE TABLE IF NOT EXISTS indicator_history (
    id             UUID         NOT NULL,
    indicator_id   UUID         NOT NULL,
    realisation_id UUID,
    target_id      UUID,
    action         VARCHAR(80)  NOT NULL,
    actor_id       UUID,
    details        TEXT,
    occurred_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_indicator_history PRIMARY KEY (id),
    CONSTRAINT fk_indicator_history_indicator FOREIGN KEY (indicator_id)
        REFERENCES indicators (id) ON DELETE CASCADE,
    CONSTRAINT fk_indicator_history_realisation FOREIGN KEY (realisation_id)
        REFERENCES indicator_realisations (id) ON DELETE SET NULL,
    CONSTRAINT fk_indicator_history_target FOREIGN KEY (target_id)
        REFERENCES indicator_targets (id) ON DELETE SET NULL,
    CONSTRAINT fk_indicator_history_actor FOREIGN KEY (actor_id)
        REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_indicator_history_action_not_blank CHECK (btrim(action) <> '')
);

CREATE INDEX IF NOT EXISTS idx_indicator_history_indicator
    ON indicator_history (indicator_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_indicator_history_realisation
    ON indicator_history (realisation_id);

-- 5. Permissions : validation des realisations ouverte aux profils de controle -
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'indicator:validate_realisation'
WHERE r.code IN ('CP', 'COORD', 'DIR')
  AND NOT EXISTS (
      SELECT 1 FROM role_permissions rp
      WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
