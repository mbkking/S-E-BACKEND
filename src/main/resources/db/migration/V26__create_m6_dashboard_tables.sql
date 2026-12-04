-- V26 : Module 6 - tableaux de bord et exports asynchrones MVP.
CREATE TABLE IF NOT EXISTS dashboard_export_jobs (
    id UUID PRIMARY KEY,
    requested_by UUID,
    organization_id UUID,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    format VARCHAR(20) NOT NULL DEFAULT 'CSV',
    filters_json JSONB,
    file_name VARCHAR(255),
    file_content BYTEA,
    content_type VARCHAR(100),
    error_message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    completed_at TIMESTAMPTZ,
    CONSTRAINT fk_dashboard_export_jobs_requested_by FOREIGN KEY (requested_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_dashboard_export_jobs_organization FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE SET NULL,
    CONSTRAINT ck_dashboard_export_jobs_status CHECK (status IN ('PENDING','READY','FAILED')),
    CONSTRAINT ck_dashboard_export_jobs_format CHECK (format IN ('CSV','JSON','XLSX','PDF'))
);

CREATE INDEX IF NOT EXISTS idx_dashboard_export_jobs_requested_by ON dashboard_export_jobs(requested_by);
CREATE INDEX IF NOT EXISTS idx_dashboard_export_jobs_status ON dashboard_export_jobs(status);
CREATE INDEX IF NOT EXISTS idx_dashboard_export_jobs_created_at ON dashboard_export_jobs(created_at);
