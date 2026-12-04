-- V36 : Module 11 - services transversaux MVP.
CREATE TABLE IF NOT EXISTS organization_settings (
    id UUID PRIMARY KEY,
    organization_id UUID,
    setting_key VARCHAR(120) NOT NULL,
    setting_value JSONB NOT NULL DEFAULT '{}'::jsonb,
    updated_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_org_settings_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_org_settings_updated_by FOREIGN KEY (updated_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT uq_org_settings_key UNIQUE (organization_id, setting_key)
);

CREATE TABLE IF NOT EXISTS notification_preferences (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL UNIQUE,
    preferences JSONB NOT NULL DEFAULT '{}'::jsonb,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_notification_preferences_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS report_jobs (
    id UUID PRIMARY KEY,
    report_type VARCHAR(80) NOT NULL,
    project_id UUID,
    filters JSONB NOT NULL DEFAULT '{}'::jsonb,
    period_start DATE,
    period_end DATE,
    format VARCHAR(20) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    requested_by UUID,
    file_name VARCHAR(255),
    content_type VARCHAR(120),
    storage_key VARCHAR(500),
    error_message TEXT,
    published_at TIMESTAMPTZ,
    extraction_date TIMESTAMPTZ,
    calculation_version VARCHAR(80),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT fk_report_jobs_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_report_jobs_requested_by FOREIGN KEY (requested_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_report_jobs_status CHECK (status IN ('PENDING','RUNNING','SUCCESS','FAILED','CANCELLED','PUBLISHED'))
);

CREATE TABLE IF NOT EXISTS import_jobs (
    id UUID PRIMARY KEY,
    import_type VARCHAR(80) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    file_name VARCHAR(255),
    requested_by UUID,
    total_rows INT NOT NULL DEFAULT 0,
    accepted_rows INT NOT NULL DEFAULT 0,
    rejected_rows INT NOT NULL DEFAULT 0,
    warning_rows INT NOT NULL DEFAULT 0,
    errors JSONB NOT NULL DEFAULT '[]'::jsonb,
    error_report_key VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT fk_import_jobs_requested_by FOREIGN KEY (requested_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_import_jobs_status CHECK (status IN ('PENDING','RUNNING','SUCCESS','FAILED','CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_report_jobs_requested_by ON report_jobs(requested_by);
CREATE INDEX IF NOT EXISTS idx_report_jobs_status ON report_jobs(status);
CREATE INDEX IF NOT EXISTS idx_import_jobs_requested_by ON import_jobs(requested_by);
CREATE INDEX IF NOT EXISTS idx_import_jobs_status ON import_jobs(status);
