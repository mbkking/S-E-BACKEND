-- Migration V44 : partages projet lecture seule (A1.2 MVP).
CREATE TABLE project_shares (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id),
    user_id UUID NOT NULL REFERENCES users(id),
    granted_by UUID REFERENCES users(id),
    read_only BOOLEAN NOT NULL DEFAULT TRUE,
    expires_at TIMESTAMP,
    revoked_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_project_share_user UNIQUE (project_id, user_id)
);
CREATE INDEX idx_project_shares_project ON project_shares(project_id);
CREATE INDEX idx_project_shares_user ON project_shares(user_id);
