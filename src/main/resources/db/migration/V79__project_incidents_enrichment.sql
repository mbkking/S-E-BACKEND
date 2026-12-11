-- V79: enrichissement registre incidents (M09, Lot 1)
ALTER TABLE project_incidents
    ADD COLUMN IF NOT EXISTS category VARCHAR(60),
    ADD COLUMN IF NOT EXISTS owner_user_id UUID REFERENCES users (id),
    ADD COLUMN IF NOT EXISTS due_date DATE,
    ADD COLUMN IF NOT EXISTS detected_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS closed_at TIMESTAMPTZ,
    ADD COLUMN IF NOT EXISTS linked_risk_id UUID,
    ADD COLUMN IF NOT EXISTS linked_activity_id UUID,
    ADD COLUMN IF NOT EXISTS linked_corrective_action_id UUID,
    ADD COLUMN IF NOT EXISTS impact VARCHAR(30);

CREATE INDEX IF NOT EXISTS ix_project_incidents_owner ON project_incidents (owner_user_id);
CREATE INDEX IF NOT EXISTS ix_project_incidents_project_status ON project_incidents (project_id, status);
