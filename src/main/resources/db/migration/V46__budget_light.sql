-- Migration V46 : budget light + permissions (A2.10 MVP).
INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), 'budget:read', 'Lire le budget projet', 'budget', 'read', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'budget:read');
INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), 'budget:manage', 'Gerer le budget projet', 'budget', 'manage', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'budget:manage');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('budget:read','budget:manage')
WHERE r.code IN ('ADMIN','FIN')
AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

CREATE TABLE budget_lines (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL REFERENCES projects(id),
    code VARCHAR(60) NOT NULL,
    label VARCHAR(255) NOT NULL,
    planned_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    committed_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    actual_amount NUMERIC(19,2) NOT NULL DEFAULT 0,
    currency VARCHAR(10) NOT NULL DEFAULT 'XOF',
    period_label VARCHAR(60),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_budget_line_project_code UNIQUE (project_id, code)
);
CREATE INDEX idx_budget_lines_project ON budget_lines(project_id);
