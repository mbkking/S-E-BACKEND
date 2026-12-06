-- V54 : finalisation du module M2 (theorie du changement, resultats enrichis,
-- workflow soumission/validation/publication, historique et liens objectifs M1).
--
-- Migration additive : les donnees existantes sont conservees. Les cadres
-- logiques deja publies restent PUBLISHED ; les brouillons existants restent
-- DRAFT et peuvent etre completes puis soumis.

-- 1. Cadre logique : theorie du changement et tracabilite du workflow ---------
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS problem_statement TEXT;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS causes TEXT;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS expected_changes TEXT;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS result_chain TEXT;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS external_conditions TEXT;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMPTZ;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS submitted_by UUID;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS validated_at TIMESTAMPTZ;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS validated_by UUID;
ALTER TABLE logframes ADD COLUMN IF NOT EXISTS source_logframe_id UUID;

ALTER TABLE logframes
    ADD CONSTRAINT fk_logframes_submitted_by FOREIGN KEY (submitted_by) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_logframes_validated_by FOREIGN KEY (validated_by) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT fk_logframes_source FOREIGN KEY (source_logframe_id) REFERENCES logframes (id) ON DELETE SET NULL;

ALTER TABLE logframes DROP CONSTRAINT IF EXISTS ck_logframes_status;
ALTER TABLE logframes
    ADD CONSTRAINT ck_logframes_status CHECK (status IN ('DRAFT','SUBMITTED','VALIDATED','PUBLISHED'));

-- 2. Resultats : responsable, periode, statut et sources de verification ------
ALTER TABLE logframe_results ADD COLUMN IF NOT EXISTS manager_id UUID;
ALTER TABLE logframe_results ADD COLUMN IF NOT EXISTS start_date DATE;
ALTER TABLE logframe_results ADD COLUMN IF NOT EXISTS end_date DATE;
ALTER TABLE logframe_results ADD COLUMN IF NOT EXISTS status VARCHAR(20) NOT NULL DEFAULT 'PLANIFIE';
ALTER TABLE logframe_results ADD COLUMN IF NOT EXISTS verification_sources TEXT;

ALTER TABLE logframe_results
    ADD CONSTRAINT fk_logframe_results_manager FOREIGN KEY (manager_id) REFERENCES users (id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_logframe_results_status CHECK (status IN ('PLANIFIE','EN_COURS','ATTEINT','ABANDONNE')),
    ADD CONSTRAINT ck_logframe_results_dates CHECK (start_date IS NULL OR end_date IS NULL OR start_date <= end_date);

-- Deduplication defensive des codes avant la contrainte d'unicite (les codes
-- sont uniques par version de cadre logique, pas au niveau projet).
WITH duplicates AS (
    SELECT id,
           row_number() OVER (PARTITION BY logframe_id, code ORDER BY created_at, id) AS rn
    FROM logframe_results
    WHERE code IS NOT NULL
)
UPDATE logframe_results r
SET code = left(r.code, 43) || '-' || d.rn
FROM duplicates d
WHERE r.id = d.id
  AND d.rn > 1;

CREATE UNIQUE INDEX IF NOT EXISTS uq_logframe_results_code
    ON logframe_results (logframe_id, code)
    WHERE code IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_logframe_results_manager ON logframe_results (manager_id);
CREATE INDEX IF NOT EXISTS idx_logframe_results_status ON logframe_results (status);

-- 3. Hypotheses : distinguer hypotheses et conditions externes ---------------
ALTER TABLE logframe_assumptions ADD COLUMN IF NOT EXISTS assumption_type VARCHAR(30) NOT NULL DEFAULT 'HYPOTHESIS';

ALTER TABLE logframe_assumptions
    ADD CONSTRAINT ck_logframe_assumptions_type CHECK (assumption_type IN ('HYPOTHESIS','EXTERNAL_CONDITION'));

-- 4. Liens resultats <-> objectifs du projet M1 -------------------------------
CREATE TABLE IF NOT EXISTS logframe_result_objectives (
    result_id    UUID NOT NULL,
    objective_id UUID NOT NULL,
    CONSTRAINT pk_logframe_result_objectives PRIMARY KEY (result_id, objective_id),
    CONSTRAINT fk_lro_result FOREIGN KEY (result_id) REFERENCES logframe_results (id) ON DELETE CASCADE,
    CONSTRAINT fk_lro_objective FOREIGN KEY (objective_id) REFERENCES project_objectives (id) ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS idx_logframe_result_objectives_objective
    ON logframe_result_objectives (objective_id);

-- 5. Historique M2 : version, resultats, hypotheses et liens ------------------
CREATE TABLE IF NOT EXISTS logframe_history (
    id           UUID         NOT NULL,
    logframe_id  UUID         NOT NULL,
    result_id    UUID,
    action       VARCHAR(100) NOT NULL,
    status_from  VARCHAR(20),
    status_to    VARCHAR(20),
    actor_id     UUID,
    comment      TEXT,
    occurred_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_logframe_history PRIMARY KEY (id),
    CONSTRAINT fk_logframe_history_logframe FOREIGN KEY (logframe_id) REFERENCES logframes (id) ON DELETE CASCADE,
    CONSTRAINT fk_logframe_history_result FOREIGN KEY (result_id) REFERENCES logframe_results (id) ON DELETE SET NULL,
    CONSTRAINT fk_logframe_history_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL
);

CREATE INDEX IF NOT EXISTS idx_logframe_history_logframe
    ON logframe_history (logframe_id, occurred_at DESC);
CREATE INDEX IF NOT EXISTS idx_logframe_history_result
    ON logframe_history (result_id);

-- 6. Permissions du workflow M2 ----------------------------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, 'logframe', v.action, v.description, now()
FROM (VALUES
    ('logframe:submit', 'submit', 'Soumettre un cadre logique pour validation')
) AS v(code, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- Le role SE porte l'ensemble du cycle de saisie/soumission.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'logframe:submit'
WHERE r.code IN ('SE', 'CP')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- Les profils de pilotage peuvent valider/retourner un cadre soumis.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'logframe:validate'
WHERE r.code IN ('DIR', 'COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

COMMENT ON COLUMN logframes.problem_statement IS 'Problematique initiale de la theorie du changement';
COMMENT ON COLUMN logframes.causes IS 'Causes identifiees de la problematique';
COMMENT ON COLUMN logframes.expected_changes IS 'Changements attendus par la theorie du changement';
COMMENT ON COLUMN logframes.result_chain IS 'Narration de la chaine de resultats (la structure causale reste portee par les resultats)';
COMMENT ON COLUMN logframes.external_conditions IS 'Conditions externes de reussite de l intervention';
COMMENT ON COLUMN logframes.submitted_by IS 'Utilisateur ayant soumis le cadre pour validation (separation des taches)';
COMMENT ON COLUMN logframes.validated_by IS 'Utilisateur ayant valide le cadre (droit logframe:validate)';
COMMENT ON COLUMN logframes.source_logframe_id IS 'Version source lors de la creation d une nouvelle version par copie';
COMMENT ON COLUMN logframe_results.manager_id IS 'Responsable du resultat (utilisateur de l organisation du projet)';
COMMENT ON COLUMN logframe_results.verification_sources IS 'Sources de verification / moyens de preuve du resultat';
COMMENT ON COLUMN logframe_results.status IS 'PLANIFIE, EN_COURS, ATTEINT ou ABANDONNE';
COMMENT ON COLUMN logframe_assumptions.assumption_type IS 'HYPOTHESIS ou EXTERNAL_CONDITION';
COMMENT ON TABLE logframe_result_objectives IS 'Association entre resultats du cadre logique et objectifs projet M1';
COMMENT ON TABLE logframe_history IS 'Historique append-only du cadre logique, de ses resultats et de ses liens';
