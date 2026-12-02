-- Script SQL V22__create_m4_forms_submissions_tables.sql du module M4.
CREATE TABLE forms (
    id UUID NOT NULL,
    project_id UUID NOT NULL,
    code VARCHAR(80) NOT NULL,
    title VARCHAR(255) NOT NULL,
    description TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    draft_schema_json TEXT,
    published_version_id UUID,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_forms PRIMARY KEY (id),
    CONSTRAINT fk_forms_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_forms_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_forms_status CHECK (status IN ('DRAFT','ACTIVE','ARCHIVED','EXPIRED')),
    CONSTRAINT ck_forms_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_forms_title_not_blank CHECK (btrim(title) <> '')
);
CREATE UNIQUE INDEX ux_forms_project_code ON forms (project_id, code);

CREATE TABLE form_versions (
    id UUID NOT NULL,
    form_id UUID NOT NULL,
    version_number INTEGER NOT NULL,
    schema_json TEXT NOT NULL,
    published_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    published_by UUID,
    CONSTRAINT pk_form_versions PRIMARY KEY (id),
    CONSTRAINT fk_form_versions_form FOREIGN KEY (form_id) REFERENCES forms (id) ON DELETE CASCADE,
    CONSTRAINT fk_form_versions_published_by FOREIGN KEY (published_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_form_versions_version_positive CHECK (version_number >= 1)
);
CREATE UNIQUE INDEX ux_form_versions_form_number ON form_versions (form_id, version_number);

ALTER TABLE forms ADD CONSTRAINT fk_forms_published_version FOREIGN KEY (published_version_id) REFERENCES form_versions (id) ON DELETE SET NULL;

CREATE TABLE submissions (
    id UUID NOT NULL,
    project_id UUID NOT NULL,
    form_id UUID NOT NULL,
    form_version_id UUID NOT NULL,
    client_uuid UUID NOT NULL,
    device_id UUID,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    latitude NUMERIC(10,7),
    longitude NUMERIC(10,7),
    client_created_at TIMESTAMPTZ,
    submitted_at TIMESTAMPTZ,
    submitted_by UUID,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_submissions PRIMARY KEY (id),
    CONSTRAINT fk_submissions_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_submissions_form FOREIGN KEY (form_id) REFERENCES forms (id) ON DELETE CASCADE,
    CONSTRAINT fk_submissions_form_version FOREIGN KEY (form_version_id) REFERENCES form_versions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_submissions_submitted_by FOREIGN KEY (submitted_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_submissions_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_submissions_status CHECK (status IN ('DRAFT','SOUMISE','VALIDEE_SUPERVISEUR','VALIDEE','REJETEE','A_CORRIGER')),
    CONSTRAINT ux_submissions_client_uuid UNIQUE (client_uuid)
);

CREATE TABLE submission_versions (
    id UUID NOT NULL,
    submission_id UUID NOT NULL,
    version_number INTEGER NOT NULL,
    payload_json TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    created_by UUID,
    CONSTRAINT pk_submission_versions PRIMARY KEY (id),
    CONSTRAINT fk_submission_versions_submission FOREIGN KEY (submission_id) REFERENCES submissions (id) ON DELETE CASCADE,
    CONSTRAINT fk_submission_versions_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_submission_versions_version_positive CHECK (version_number >= 1)
);
CREATE UNIQUE INDEX ux_submission_versions_sub_number ON submission_versions (submission_id, version_number);

CREATE TABLE submission_decisions (
    id UUID NOT NULL,
    submission_id UUID NOT NULL,
    decision VARCHAR(30) NOT NULL,
    reason TEXT,
    actor_id UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_submission_decisions PRIMARY KEY (id),
    CONSTRAINT fk_submission_decisions_submission FOREIGN KEY (submission_id) REFERENCES submissions (id) ON DELETE CASCADE,
    CONSTRAINT fk_submission_decisions_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_submission_decisions_decision CHECK (decision IN ('SUBMIT','VALIDATE_SUPERVISOR','VALIDATE_FINAL','REJECT','REQUEST_CORRECTION'))
);

CREATE TABLE sync_receipts (
    id UUID NOT NULL,
    device_id UUID,
    client_uuid UUID NOT NULL,
    submission_id UUID,
    status VARCHAR(20) NOT NULL,
    message TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_sync_receipts PRIMARY KEY (id),
    CONSTRAINT fk_sync_receipts_submission FOREIGN KEY (submission_id) REFERENCES submissions (id) ON DELETE SET NULL,
    CONSTRAINT ck_sync_receipts_status CHECK (status IN ('ACCEPTED','DUPLICATE','CONFLICT','REJECTED')),
    CONSTRAINT ux_sync_receipts_client_uuid UNIQUE (client_uuid)
);

CREATE TABLE attachments (
    id UUID NOT NULL,
    submission_id UUID,
    client_uuid UUID,
    filename VARCHAR(255),
    content_type VARCHAR(100),
    sha256 VARCHAR(64),
    size_bytes BIGINT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_attachments PRIMARY KEY (id),
    CONSTRAINT fk_attachments_submission FOREIGN KEY (submission_id) REFERENCES submissions (id) ON DELETE CASCADE,
    CONSTRAINT fk_attachments_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_attachments_status CHECK (status IN ('PENDING','UPLOADED','REJECTED'))
);

CREATE INDEX idx_forms_project ON forms (project_id);
CREATE INDEX idx_submissions_project ON submissions (project_id);
CREATE INDEX idx_submissions_form ON submissions (form_id);
CREATE INDEX idx_submissions_status ON submissions (status);
CREATE INDEX idx_sync_receipts_device ON sync_receipts (device_id);
