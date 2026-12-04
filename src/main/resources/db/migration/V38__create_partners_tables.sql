-- V38 : partenaires et associations projet-partenaire (A2.2).
CREATE TABLE IF NOT EXISTS partners (
    id UUID PRIMARY KEY,
    name VARCHAR(200) NOT NULL,
    contact_email VARCHAR(200),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS project_partners (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    partner_id UUID NOT NULL,
    role VARCHAR(100),
    start_date DATE,
    end_date DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_project_partners_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_project_partners_partner FOREIGN KEY (partner_id) REFERENCES partners(id),
    CONSTRAINT uq_project_partner UNIQUE (project_id, partner_id)
);
CREATE INDEX IF NOT EXISTS idx_project_partners_project ON project_partners(project_id);
