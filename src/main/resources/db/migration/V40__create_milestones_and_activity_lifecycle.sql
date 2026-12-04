-- V40 : A2.3 jalons et cycle de vie activites.
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS weight NUMERIC(10,2);
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS completed_at TIMESTAMPTZ;
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS cancelled_reason TEXT;

ALTER TABLE projects ADD COLUMN IF NOT EXISTS progress_method VARCHAR(40) NOT NULL DEFAULT 'QUANTITY_RATIO';

CREATE TABLE IF NOT EXISTS activity_milestones (
    id UUID PRIMARY KEY,
    activity_id UUID NOT NULL,
    title VARCHAR(255) NOT NULL,
    planned_date DATE,
    weight NUMERIC(10,2),
    deliverable TEXT,
    completed_at TIMESTAMPTZ,
    completed_comment TEXT,
    evidence_document_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_activity_milestones_activity FOREIGN KEY (activity_id) REFERENCES project_activities(id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_activity_milestones_activity ON activity_milestones(activity_id);
