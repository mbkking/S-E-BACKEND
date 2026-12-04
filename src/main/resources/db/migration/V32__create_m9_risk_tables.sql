-- V32 : Module 9 - risques, evaluations, mesures d'attenuation.
CREATE TABLE IF NOT EXISTS risks (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    code VARCHAR(100),
    title VARCHAR(255) NOT NULL,
    category VARCHAR(100),
    description TEXT,
    probability INT NOT NULL,
    impact INT NOT NULL,
    criticality INT NOT NULL,
    owner_id UUID,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    activity_id UUID,
    result_id UUID,
    corrective_action_id UUID,
    residual_risk_id UUID,
    justification TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_risks_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_risks_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_risks_residual FOREIGN KEY (residual_risk_id) REFERENCES risks(id) ON DELETE SET NULL,
    CONSTRAINT ck_risks_probability CHECK (probability BETWEEN 1 AND 5),
    CONSTRAINT ck_risks_impact CHECK (impact BETWEEN 1 AND 5),
    CONSTRAINT ck_risks_status CHECK (status IN ('OPEN','UNDER_MONITORING','MITIGATED','CLOSED'))
);

CREATE TABLE IF NOT EXISTS risk_assessments (
    id UUID PRIMARY KEY,
    risk_id UUID NOT NULL,
    probability INT NOT NULL,
    impact INT NOT NULL,
    criticality INT NOT NULL,
    status VARCHAR(30),
    comment TEXT,
    assessed_by UUID,
    assessed_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_risk_assessments_risk FOREIGN KEY (risk_id) REFERENCES risks(id) ON DELETE CASCADE,
    CONSTRAINT fk_risk_assessments_by FOREIGN KEY (assessed_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_risk_assessments_probability CHECK (probability BETWEEN 1 AND 5),
    CONSTRAINT ck_risk_assessments_impact CHECK (impact BETWEEN 1 AND 5)
);

CREATE TABLE IF NOT EXISTS risk_mitigations (
    id UUID PRIMARY KEY,
    risk_id UUID NOT NULL,
    description TEXT NOT NULL,
    owner_id UUID,
    due_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_risk_mitigations_risk FOREIGN KEY (risk_id) REFERENCES risks(id) ON DELETE CASCADE,
    CONSTRAINT fk_risk_mitigations_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_risk_mitigations_status CHECK (status IN ('PLANNED','IN_PROGRESS','DONE','CANCELLED'))
);

CREATE TABLE IF NOT EXISTS risk_mitigation_updates (
    id UUID PRIMARY KEY,
    mitigation_id UUID NOT NULL,
    progress_comment TEXT,
    evidence_document_id UUID,
    status VARCHAR(30),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_risk_mitigation_updates_mitigation FOREIGN KEY (mitigation_id) REFERENCES risk_mitigations(id) ON DELETE CASCADE,
    CONSTRAINT fk_risk_mitigation_updates_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_risk_mitigation_updates_status CHECK (status IS NULL OR status IN ('PLANNED','IN_PROGRESS','DONE','CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_risks_project ON risks(project_id);
CREATE INDEX IF NOT EXISTS idx_risks_status ON risks(status);
CREATE INDEX IF NOT EXISTS idx_risk_assessments_risk ON risk_assessments(risk_id);
CREATE INDEX IF NOT EXISTS idx_risk_mitigations_risk ON risk_mitigations(risk_id);
CREATE INDEX IF NOT EXISTS idx_risk_mitigation_updates_mitigation ON risk_mitigation_updates(mitigation_id);
