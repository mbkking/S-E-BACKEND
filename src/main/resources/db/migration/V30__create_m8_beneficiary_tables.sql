-- V30 : Module 8 - beneficiaires, menages, interventions, doublons.
CREATE TABLE IF NOT EXISTS beneficiaries (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    full_name VARCHAR(255) NOT NULL,
    birth_date DATE,
    gender VARCHAR(30),
    phone VARCHAR(50),
    national_id_ref VARCHAR(100),
    village_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_beneficiaries_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_beneficiaries_village FOREIGN KEY (village_id) REFERENCES villages(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS households (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    household_code VARCHAR(100),
    head_name VARCHAR(255),
    village_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_households_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_households_village FOREIGN KEY (village_id) REFERENCES villages(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS household_members (
    id UUID PRIMARY KEY,
    household_id UUID NOT NULL,
    beneficiary_id UUID NOT NULL,
    relationship VARCHAR(100),
    start_date DATE,
    end_date DATE,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_household_members_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE CASCADE,
    CONSTRAINT fk_household_members_beneficiary FOREIGN KEY (beneficiary_id) REFERENCES beneficiaries(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS beneficiary_projects (
    id UUID PRIMARY KEY,
    beneficiary_id UUID NOT NULL,
    project_id UUID NOT NULL,
    direct_indirect VARCHAR(20) NOT NULL,
    registered_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID,
    CONSTRAINT fk_beneficiary_projects_beneficiary FOREIGN KEY (beneficiary_id) REFERENCES beneficiaries(id) ON DELETE CASCADE,
    CONSTRAINT fk_beneficiary_projects_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_beneficiary_projects_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_beneficiary_projects_direct CHECK (direct_indirect IN ('DIRECT','INDIRECT')),
    CONSTRAINT uq_beneficiary_project UNIQUE (beneficiary_id, project_id)
);

CREATE TABLE IF NOT EXISTS interventions (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    beneficiary_id UUID,
    household_id UUID,
    activity_id UUID,
    type VARCHAR(100) NOT NULL,
    direct_indirect VARCHAR(20) NOT NULL,
    occurred_at DATE NOT NULL,
    quantity NUMERIC(19,4),
    unit VARCHAR(50),
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    evidence_document_ids JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_interventions_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_interventions_beneficiary FOREIGN KEY (beneficiary_id) REFERENCES beneficiaries(id) ON DELETE SET NULL,
    CONSTRAINT fk_interventions_household FOREIGN KEY (household_id) REFERENCES households(id) ON DELETE SET NULL,
    CONSTRAINT fk_interventions_activity FOREIGN KEY (activity_id) REFERENCES project_activities(id) ON DELETE SET NULL,
    CONSTRAINT fk_interventions_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_interventions_direct CHECK (direct_indirect IN ('DIRECT','INDIRECT')),
    CONSTRAINT ck_interventions_status CHECK (status IN ('DRAFT','SUBMITTED','VALIDATED','REJECTED'))
);

CREATE TABLE IF NOT EXISTS duplicate_cases (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    beneficiary_id UUID NOT NULL,
    candidate_beneficiary_id UUID NOT NULL,
    score NUMERIC(5,2),
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    resolution VARCHAR(30),
    resolved_by UUID,
    resolved_at TIMESTAMPTZ,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_duplicate_cases_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_duplicate_cases_beneficiary FOREIGN KEY (beneficiary_id) REFERENCES beneficiaries(id) ON DELETE CASCADE,
    CONSTRAINT fk_duplicate_cases_candidate FOREIGN KEY (candidate_beneficiary_id) REFERENCES beneficiaries(id) ON DELETE CASCADE,
    CONSTRAINT fk_duplicate_cases_resolved_by FOREIGN KEY (resolved_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_duplicate_cases_status CHECK (status IN ('OPEN','RESOLVED')),
    CONSTRAINT ck_duplicate_cases_resolution CHECK (resolution IS NULL OR resolution IN ('KEEP_SEPARATE','MERGE'))
);

CREATE INDEX IF NOT EXISTS idx_beneficiaries_org ON beneficiaries(organization_id);
CREATE INDEX IF NOT EXISTS idx_households_org ON households(organization_id);
CREATE INDEX IF NOT EXISTS idx_household_members_household ON household_members(household_id);
CREATE INDEX IF NOT EXISTS idx_household_members_beneficiary ON household_members(beneficiary_id);
CREATE INDEX IF NOT EXISTS idx_beneficiary_projects_project ON beneficiary_projects(project_id);
CREATE INDEX IF NOT EXISTS idx_interventions_project ON interventions(project_id);
CREATE INDEX IF NOT EXISTS idx_interventions_beneficiary ON interventions(beneficiary_id);
CREATE INDEX IF NOT EXISTS idx_duplicate_cases_org ON duplicate_cases(organization_id);
