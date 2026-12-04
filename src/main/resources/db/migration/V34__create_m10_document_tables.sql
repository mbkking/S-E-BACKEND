-- V34 : Module 10 - gestion documentaire MVP.
CREATE TABLE IF NOT EXISTS documents (
    id UUID PRIMARY KEY,
    project_id UUID,
    owner_id UUID,
    title VARCHAR(255) NOT NULL,
    category VARCHAR(100),
    confidentiality VARCHAR(30) NOT NULL DEFAULT 'PROJECT',
    related_entity_type VARCHAR(100),
    related_entity_id UUID,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    current_version_id UUID,
    archived_reason TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_documents_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_documents_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_documents_confidentiality CHECK (confidentiality IN ('PUBLIC_PROJECT','PROJECT','CONFIDENTIAL','RESTRICTED')),
    CONSTRAINT ck_documents_status CHECK (status IN ('DRAFT','ACTIVE','ARCHIVED','DELETED'))
);

CREATE TABLE IF NOT EXISTS document_versions (
    id UUID PRIMARY KEY,
    document_id UUID NOT NULL,
    version_number INT NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(150) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256 VARCHAR(64),
    storage_key VARCHAR(500),
    upload_session_id VARCHAR(100),
    finalized BOOLEAN NOT NULL DEFAULT FALSE,
    antivirus_status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_document_versions_document FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE,
    CONSTRAINT fk_document_versions_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT uq_document_versions_number UNIQUE (document_id, version_number),
    CONSTRAINT ck_document_versions_av CHECK (antivirus_status IN ('PENDING','CLEAN','SKIPPED','INFECTED','FAILED'))
);

ALTER TABLE documents ADD CONSTRAINT fk_documents_current_version FOREIGN KEY (current_version_id) REFERENCES document_versions(id) ON DELETE SET NULL;

CREATE TABLE IF NOT EXISTS document_download_tokens (
    id UUID PRIMARY KEY,
    document_id UUID NOT NULL,
    version_id UUID NOT NULL,
    token VARCHAR(120) NOT NULL UNIQUE,
    purpose VARCHAR(20) NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    used_at TIMESTAMPTZ,
    CONSTRAINT fk_document_tokens_document FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE,
    CONSTRAINT fk_document_tokens_version FOREIGN KEY (version_id) REFERENCES document_versions(id) ON DELETE CASCADE,
    CONSTRAINT fk_document_tokens_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_document_tokens_purpose CHECK (purpose IN ('PREVIEW','DOWNLOAD'))
);

CREATE INDEX IF NOT EXISTS idx_documents_project ON documents(project_id);
CREATE INDEX IF NOT EXISTS idx_documents_status ON documents(status);
CREATE INDEX IF NOT EXISTS idx_document_versions_document ON document_versions(document_id);
CREATE INDEX IF NOT EXISTS idx_document_tokens_token ON document_download_tokens(token);
