-- Migration V45 : delegations d approbation (A2.6 MVP).
CREATE TABLE approval_delegations (
    id UUID PRIMARY KEY,
    delegator_user_id UUID NOT NULL REFERENCES users(id),
    delegate_user_id UUID NOT NULL REFERENCES users(id),
    project_id UUID REFERENCES projects(id),
    module_code VARCHAR(60) NOT NULL DEFAULT 'REPORT',
    starts_at TIMESTAMP NOT NULL,
    ends_at TIMESTAMP NOT NULL,
    reason VARCHAR(500),
    revoked_at TIMESTAMP,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT ck_approval_delegation_dates CHECK (ends_at >= starts_at),
    CONSTRAINT ck_approval_delegation_distinct CHECK (delegator_user_id <> delegate_user_id)
);
CREATE INDEX idx_approval_delegations_delegate ON approval_delegations(delegate_user_id);
CREATE INDEX idx_approval_delegations_project ON approval_delegations(project_id);
