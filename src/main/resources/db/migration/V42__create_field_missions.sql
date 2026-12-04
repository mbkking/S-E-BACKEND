-- V42 : missions agent terrain (A1.5).
CREATE TABLE IF NOT EXISTS field_missions (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    agent_user_id UUID,
    title VARCHAR(255) NOT NULL,
    objective TEXT,
    location VARCHAR(255),
    planned_start TIMESTAMPTZ,
    planned_end TIMESTAMPTZ,
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    report TEXT,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_field_missions_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_field_missions_agent FOREIGN KEY (agent_user_id) REFERENCES users(id)
);
CREATE INDEX IF NOT EXISTS idx_field_missions_project ON field_missions(project_id);
CREATE INDEX IF NOT EXISTS idx_field_missions_agent ON field_missions(agent_user_id);
