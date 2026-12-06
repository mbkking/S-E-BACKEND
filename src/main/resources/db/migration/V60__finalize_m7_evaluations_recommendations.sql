-- V60 : finalisation du module M7 (evaluations, criteres, constats, preuves,
-- recommandations et suivi de mise en oeuvre).
--
-- Migration strictement additive : V28/V29 ne sont pas modifiees. Les colonnes
-- existantes sont conservees et completees ; les nouvelles contraintes ne
-- s'appliquent qu'aux valeurs autorisees par le workflow M7 final.

-- 1. Evaluation : objectif, methodologie, periode reelle et tracabilite du
--    workflow de validation/publication.
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS objective TEXT;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS methodology TEXT;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS actual_start DATE;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS actual_end DATE;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS started_at TIMESTAMPTZ;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS submitted_by UUID;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS approved_by UUID;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS validated_at TIMESTAMPTZ;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS validation_comment TEXT;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS rejected_at TIMESTAMPTZ;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS rejected_by UUID;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS rejection_reason TEXT;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS published_by UUID;
ALTER TABLE evaluations ADD COLUMN IF NOT EXISTS report_document_id UUID;

ALTER TABLE evaluations DROP CONSTRAINT IF EXISTS fk_evaluations_submitted_by;
ALTER TABLE evaluations ADD CONSTRAINT fk_evaluations_submitted_by
    FOREIGN KEY (submitted_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE evaluations DROP CONSTRAINT IF EXISTS fk_evaluations_approved_by;
ALTER TABLE evaluations ADD CONSTRAINT fk_evaluations_approved_by
    FOREIGN KEY (approved_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE evaluations DROP CONSTRAINT IF EXISTS fk_evaluations_rejected_by;
ALTER TABLE evaluations ADD CONSTRAINT fk_evaluations_rejected_by
    FOREIGN KEY (rejected_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE evaluations DROP CONSTRAINT IF EXISTS fk_evaluations_published_by;
ALTER TABLE evaluations ADD CONSTRAINT fk_evaluations_published_by
    FOREIGN KEY (published_by) REFERENCES users(id) ON DELETE SET NULL;

ALTER TABLE evaluations DROP CONSTRAINT IF EXISTS ck_evaluations_planned_dates;
ALTER TABLE evaluations ADD CONSTRAINT ck_evaluations_planned_dates
    CHECK (planned_end IS NULL OR planned_start IS NULL OR planned_end >= planned_start);
ALTER TABLE evaluations DROP CONSTRAINT IF EXISTS ck_evaluations_actual_dates;
ALTER TABLE evaluations ADD CONSTRAINT ck_evaluations_actual_dates
    CHECK (actual_end IS NULL OR actual_start IS NULL OR actual_end >= actual_start);

CREATE INDEX IF NOT EXISTS idx_evaluations_project_type_status
    ON evaluations(project_id, type, status);
CREATE INDEX IF NOT EXISTS idx_evaluations_planned_period
    ON evaluations(project_id, planned_start, planned_end);

-- 2. Equipe d'evaluation / evaluateurs.
CREATE TABLE IF NOT EXISTS evaluation_evaluators (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    user_id UUID NOT NULL,
    role VARCHAR(30) NOT NULL DEFAULT 'MEMBER',
    added_by UUID,
    added_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evaluation_evaluators_evaluation FOREIGN KEY (evaluation_id)
        REFERENCES evaluations(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluation_evaluators_user FOREIGN KEY (user_id)
        REFERENCES users(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluation_evaluators_added_by FOREIGN KEY (added_by)
        REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT uq_evaluation_evaluators UNIQUE (evaluation_id, user_id),
    CONSTRAINT ck_evaluation_evaluators_role
        CHECK (role IN ('LEAD','MEMBER','EXPERT','OBSERVER'))
);
CREATE INDEX IF NOT EXISTS idx_evaluation_evaluators_user
    ON evaluation_evaluators(user_id);

-- 3. Historique du workflow d'evaluation (append-only applicatif).
CREATE TABLE IF NOT EXISTS evaluation_history (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    action VARCHAR(40) NOT NULL,
    from_status VARCHAR(30),
    to_status VARCHAR(30),
    comment TEXT,
    actor_id UUID,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evaluation_history_evaluation FOREIGN KEY (evaluation_id)
        REFERENCES evaluations(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluation_history_actor FOREIGN KEY (actor_id)
        REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_evaluation_history_action CHECK (btrim(action) <> '')
);
CREATE INDEX IF NOT EXISTS idx_evaluation_history_evaluation
    ON evaluation_history(evaluation_id, occurred_at DESC);

-- 4. Versions du rapport publie : version, date, auteur et instantane JSON.
CREATE TABLE IF NOT EXISTS evaluation_report_versions (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    version_number INT NOT NULL,
    published_by UUID,
    published_at TIMESTAMPTZ NOT NULL,
    document_id UUID,
    snapshot JSONB NOT NULL,
    comment TEXT,
    CONSTRAINT fk_evaluation_report_versions_evaluation FOREIGN KEY (evaluation_id)
        REFERENCES evaluations(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluation_report_versions_published_by FOREIGN KEY (published_by)
        REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT uq_evaluation_report_versions UNIQUE (evaluation_id, version_number),
    CONSTRAINT ck_evaluation_report_versions_number CHECK (version_number >= 1)
);
CREATE INDEX IF NOT EXISTS idx_evaluation_report_versions_evaluation
    ON evaluation_report_versions(evaluation_id, version_number DESC);

-- 5. Criteres OCDE-CAD : ponderation, valeur, source de verification et
--    justification.
ALTER TABLE evaluation_criteria ADD COLUMN IF NOT EXISTS weight NUMERIC(5,2) NOT NULL DEFAULT 1;
ALTER TABLE evaluation_criteria ADD COLUMN IF NOT EXISTS rating_value NUMERIC(4,2);
ALTER TABLE evaluation_criteria ADD COLUMN IF NOT EXISTS verification_source TEXT;
ALTER TABLE evaluation_criteria ADD COLUMN IF NOT EXISTS justification TEXT;
ALTER TABLE evaluation_criteria DROP CONSTRAINT IF EXISTS ck_evaluation_criteria_weight;
ALTER TABLE evaluation_criteria ADD CONSTRAINT ck_evaluation_criteria_weight
    CHECK (weight >= 0);
ALTER TABLE evaluation_criteria DROP CONSTRAINT IF EXISTS ck_evaluation_criteria_rating_value;
ALTER TABLE evaluation_criteria ADD CONSTRAINT ck_evaluation_criteria_rating_value
    CHECK (rating_value IS NULL OR (rating_value >= 0 AND rating_value <= 5));

-- 6. Questions : type de reponse, options, ponderation, source de verification,
--    reponse et justification.
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS response_type VARCHAR(30) NOT NULL DEFAULT 'TEXT';
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS options JSONB;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS weight NUMERIC(5,2) NOT NULL DEFAULT 1;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS required BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS verification_source TEXT;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS guidance TEXT;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS response_text TEXT;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS response_value NUMERIC(18,4);
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS response_options JSONB;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS response_justification TEXT;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS responded_by UUID;
ALTER TABLE evaluation_questions ADD COLUMN IF NOT EXISTS responded_at TIMESTAMPTZ;
ALTER TABLE evaluation_questions DROP CONSTRAINT IF EXISTS fk_evaluation_questions_responded_by;
ALTER TABLE evaluation_questions ADD CONSTRAINT fk_evaluation_questions_responded_by
    FOREIGN KEY (responded_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE evaluation_questions DROP CONSTRAINT IF EXISTS ck_evaluation_questions_response_type;
ALTER TABLE evaluation_questions ADD CONSTRAINT ck_evaluation_questions_response_type
    CHECK (response_type IN ('TEXT','YES_NO','SCALE','NUMBER','DATE','SELECT','MULTI_SELECT'));
ALTER TABLE evaluation_questions DROP CONSTRAINT IF EXISTS ck_evaluation_questions_weight;
ALTER TABLE evaluation_questions ADD CONSTRAINT ck_evaluation_questions_weight
    CHECK (weight >= 0);

-- 7. Methodes : description et source de verification.
ALTER TABLE evaluation_methods ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE evaluation_methods ADD COLUMN IF NOT EXISTS verification_source TEXT;

-- 8. Constats : description, analyse, source et importance.
ALTER TABLE evaluation_findings ADD COLUMN IF NOT EXISTS description TEXT;
ALTER TABLE evaluation_findings ADD COLUMN IF NOT EXISTS analysis TEXT;
ALTER TABLE evaluation_findings ADD COLUMN IF NOT EXISTS source TEXT;
ALTER TABLE evaluation_findings ADD COLUMN IF NOT EXISTS importance VARCHAR(20);
ALTER TABLE evaluation_findings DROP CONSTRAINT IF EXISTS ck_evaluation_findings_importance;
ALTER TABLE evaluation_findings ADD CONSTRAINT ck_evaluation_findings_importance
    CHECK (importance IS NULL OR importance IN ('LOW','MEDIUM','HIGH','CRITICAL'));
CREATE INDEX IF NOT EXISTS idx_evaluation_findings_importance
    ON evaluation_findings(evaluation_id, importance);

-- 9. Preuves : document M10 ou reference externe, source et titre.
ALTER TABLE evaluation_finding_evidence ALTER COLUMN document_id DROP NOT NULL;
ALTER TABLE evaluation_finding_evidence ADD COLUMN IF NOT EXISTS reference VARCHAR(500);
ALTER TABLE evaluation_finding_evidence ADD COLUMN IF NOT EXISTS source VARCHAR(255);
ALTER TABLE evaluation_finding_evidence ADD COLUMN IF NOT EXISTS title VARCHAR(255);
ALTER TABLE evaluation_finding_evidence DROP CONSTRAINT IF EXISTS ck_evaluation_finding_evidence_ref;
ALTER TABLE evaluation_finding_evidence ADD CONSTRAINT ck_evaluation_finding_evidence_ref
    CHECK (document_id IS NOT NULL OR reference IS NOT NULL);

-- 10. Recommandations : action proposee, avancement, preuve, constat associe,
--     verification et cloture.
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS proposed_action TEXT;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS progress_percent INT NOT NULL DEFAULT 0;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS evidence_document_ids JSONB;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS implementation_note TEXT;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS finding_id UUID;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS verification_comment TEXT;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS closed_by UUID;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS closure_comment TEXT;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS cancelled_reason TEXT;
ALTER TABLE recommendations ADD COLUMN IF NOT EXISTS last_progress_at TIMESTAMPTZ;
ALTER TABLE recommendations DROP CONSTRAINT IF EXISTS fk_recommendations_finding;
ALTER TABLE recommendations ADD CONSTRAINT fk_recommendations_finding
    FOREIGN KEY (finding_id) REFERENCES evaluation_findings(id) ON DELETE SET NULL;
ALTER TABLE recommendations DROP CONSTRAINT IF EXISTS fk_recommendations_closed_by;
ALTER TABLE recommendations ADD CONSTRAINT fk_recommendations_closed_by
    FOREIGN KEY (closed_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE recommendations DROP CONSTRAINT IF EXISTS ck_recommendations_progress;
ALTER TABLE recommendations ADD CONSTRAINT ck_recommendations_progress
    CHECK (progress_percent >= 0 AND progress_percent <= 100);
ALTER TABLE recommendations DROP CONSTRAINT IF EXISTS ck_recommendations_status;
ALTER TABLE recommendations ADD CONSTRAINT ck_recommendations_status
    CHECK (status IN ('OPEN','IN_PROGRESS','IMPLEMENTED','VERIFIED','CLOSED','CANCELLED'));
CREATE INDEX IF NOT EXISTS idx_recommendations_status_due
    ON recommendations(status, due_date);
CREATE INDEX IF NOT EXISTS idx_recommendations_finding
    ON recommendations(finding_id);

-- 11. Historique des recommandations : type de transition et preuves.
ALTER TABLE recommendation_updates ADD COLUMN IF NOT EXISTS update_type VARCHAR(30);
ALTER TABLE recommendation_updates ADD COLUMN IF NOT EXISTS evidence_document_ids JSONB;
ALTER TABLE recommendation_updates DROP CONSTRAINT IF EXISTS ck_recommendation_updates_status;
ALTER TABLE recommendation_updates ADD CONSTRAINT ck_recommendation_updates_status
    CHECK (status IS NULL OR status IN ('OPEN','IN_PROGRESS','IMPLEMENTED','VERIFIED','CLOSED','CANCELLED'));
ALTER TABLE recommendation_updates DROP CONSTRAINT IF EXISTS ck_recommendation_updates_type;
ALTER TABLE recommendation_updates ADD CONSTRAINT ck_recommendation_updates_type
    CHECK (update_type IS NULL OR update_type IN
        ('CREATED','UPDATED','ASSIGNED','PROGRESS','IMPLEMENTED','VERIFIED','CLOSED','CANCELLED'));

-- 12. Index de lecture pour le suivi des recommandations.
CREATE INDEX IF NOT EXISTS idx_recommendations_owner_status
    ON recommendations(owner_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_evaluation_evaluators_evaluation
    ON evaluation_evaluators(evaluation_id, role);
