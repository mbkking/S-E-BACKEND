-- V24 : Module 5 - suivi execution, avancement activites, actions correctives.
-- Aligne les statuts d'activite M1 vers M5 (M5-V01).

UPDATE project_activities SET status = 'PLANIFIEE' WHERE status = 'PLANNED';

ALTER TABLE project_activities
    ALTER COLUMN status SET DEFAULT 'PLANIFIEE';

ALTER TABLE project_activities
    ADD CONSTRAINT ck_project_activities_status_m5
    CHECK (status IN ('PLANIFIEE','AFFECTEE','EN_COURS','EN_RETARD','ACHEVEE','ANNULEE','PLANNED'));

CREATE TABLE IF NOT EXISTS activity_progress (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    activity_id UUID NOT NULL,
    quantity_completed NUMERIC(19,2),
    unit VARCHAR(50),
    reported_at DATE NOT NULL,
    comment TEXT,
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    reported_by UUID,
    validated_by UUID,
    validated_at TIMESTAMPTZ,
    evidence_document_ids JSONB,
    corrective_of_progress_id UUID,
    version_number INT NOT NULL DEFAULT 1,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_activity_progress_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_progress_activity FOREIGN KEY (activity_id) REFERENCES project_activities(id) ON DELETE CASCADE,
    CONSTRAINT fk_activity_progress_reported_by FOREIGN KEY (reported_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_activity_progress_validated_by FOREIGN KEY (validated_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_activity_progress_corrective_of FOREIGN KEY (corrective_of_progress_id) REFERENCES activity_progress(id) ON DELETE SET NULL,
    CONSTRAINT ck_activity_progress_status CHECK (status IN ('DRAFT','SUBMITTED','VALIDATED','REJECTED')),
    CONSTRAINT ck_activity_progress_quantity_non_negative CHECK (quantity_completed IS NULL OR quantity_completed >= 0),
    CONSTRAINT ck_activity_progress_version_positive CHECK (version_number >= 1)
);

CREATE INDEX IF NOT EXISTS idx_activity_progress_project ON activity_progress(project_id);
CREATE INDEX IF NOT EXISTS idx_activity_progress_activity ON activity_progress(activity_id);
CREATE INDEX IF NOT EXISTS idx_activity_progress_status ON activity_progress(status);
CREATE INDEX IF NOT EXISTS idx_activity_progress_reported_at ON activity_progress(reported_at);

CREATE TABLE IF NOT EXISTS corrective_actions (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    activity_id UUID,
    risk_id UUID,
    reason TEXT NOT NULL,
    action_description TEXT NOT NULL,
    owner_id UUID,
    due_date DATE,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(20) NOT NULL DEFAULT 'OPEN',
    created_by UUID,
    closed_at TIMESTAMPTZ,
    close_comment TEXT,
    close_evidence JSONB,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_corrective_actions_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_corrective_actions_activity FOREIGN KEY (activity_id) REFERENCES project_activities(id) ON DELETE SET NULL,
    CONSTRAINT fk_corrective_actions_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_corrective_actions_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_corrective_actions_status CHECK (status IN ('OPEN','IN_PROGRESS','DONE','CANCELLED')),
    CONSTRAINT ck_corrective_actions_priority CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL'))
);

CREATE INDEX IF NOT EXISTS idx_corrective_actions_project ON corrective_actions(project_id);
CREATE INDEX IF NOT EXISTS idx_corrective_actions_activity ON corrective_actions(activity_id);
CREATE INDEX IF NOT EXISTS idx_corrective_actions_owner ON corrective_actions(owner_id);
CREATE INDEX IF NOT EXISTS idx_corrective_actions_status ON corrective_actions(status);
CREATE INDEX IF NOT EXISTS idx_corrective_actions_due_date ON corrective_actions(due_date);

CREATE TABLE IF NOT EXISTS corrective_action_updates (
    id UUID PRIMARY KEY,
    corrective_action_id UUID NOT NULL,
    progress_comment TEXT,
    progress_percent INT,
    status VARCHAR(20),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_corrective_action_updates_action FOREIGN KEY (corrective_action_id) REFERENCES corrective_actions(id) ON DELETE CASCADE,
    CONSTRAINT fk_corrective_action_updates_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_corrective_action_updates_percent CHECK (progress_percent IS NULL OR (progress_percent >= 0 AND progress_percent <= 100)),
    CONSTRAINT ck_corrective_action_updates_status CHECK (status IS NULL OR status IN ('OPEN','IN_PROGRESS','DONE','CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_corrective_action_updates_action ON corrective_action_updates(corrective_action_id);
