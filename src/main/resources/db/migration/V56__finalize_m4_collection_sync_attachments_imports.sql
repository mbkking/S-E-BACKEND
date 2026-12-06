-- Script SQL V56__finalize_m4_collection_sync_attachments_imports.sql : finalisation M4.
-- Corrections M4-FINAL (2026-12-06) : collecte terrain (agent/zone/date/repondant),
-- stockage reel des pieces jointes, propriete des appareils de synchronisation,
-- historique d'import CSV/Excel. Migration strictement additive (V22/V23/V50 non modifiees).

-- 1. Collecte : attribution, zone, date, repondant/beneficiaire.
ALTER TABLE submissions ADD COLUMN assigned_to UUID;
ALTER TABLE submissions ADD CONSTRAINT fk_submissions_assigned_to FOREIGN KEY (assigned_to) REFERENCES users (id) ON DELETE SET NULL;
ALTER TABLE submissions ADD COLUMN zone_id UUID;
ALTER TABLE submissions ADD CONSTRAINT fk_submissions_zone FOREIGN KEY (zone_id) REFERENCES project_zones (id) ON DELETE SET NULL;
ALTER TABLE submissions ADD COLUMN collection_date DATE;
ALTER TABLE submissions ADD COLUMN respondent_type VARCHAR(30);
ALTER TABLE submissions ADD COLUMN respondent_ref VARCHAR(255);
ALTER TABLE submissions ADD COLUMN beneficiary_id UUID;
ALTER TABLE submissions ADD CONSTRAINT fk_submissions_beneficiary FOREIGN KEY (beneficiary_id) REFERENCES beneficiaries (id) ON DELETE SET NULL;
ALTER TABLE submissions ADD CONSTRAINT ck_submissions_respondent_type CHECK (respondent_type IS NULL OR respondent_type IN ('BENEFICIAIRE','REPONDANT','AUTRE'));
CREATE INDEX idx_submissions_assigned_to ON submissions (assigned_to);
CREATE INDEX idx_submissions_zone ON submissions (zone_id);

-- 2. Pieces jointes : fragments reellement stockes, hash serveur, finalisation, nettoyage.
ALTER TABLE attachments ADD COLUMN storage_key VARCHAR(512);
ALTER TABLE attachments ADD COLUMN chunk_count INTEGER NOT NULL DEFAULT 0;
ALTER TABLE attachments ADD COLUMN finalized_at TIMESTAMPTZ;
ALTER TABLE attachments ADD COLUMN expires_at TIMESTAMPTZ;
ALTER TABLE attachments DROP CONSTRAINT ck_attachments_status;
ALTER TABLE attachments ADD CONSTRAINT ck_attachments_status CHECK (status IN ('PENDING','UPLOADING','UPLOADED','REJECTED'));
CREATE INDEX idx_attachments_status_created ON attachments (status, created_at);
CREATE INDEX idx_attachments_submission ON attachments (submission_id);

-- 3. Synchronisation : proprietaire de l'appareil (anti-IDOR /sync/status).
CREATE TABLE sync_devices (
    device_id UUID NOT NULL,
    owner_id UUID NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_sync_devices PRIMARY KEY (device_id),
    CONSTRAINT fk_sync_devices_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE CASCADE
);
CREATE INDEX idx_sync_devices_owner ON sync_devices (owner_id);

ALTER TABLE sync_receipts ADD COLUMN owner_id UUID;
ALTER TABLE sync_receipts ADD CONSTRAINT fk_sync_receipts_owner FOREIGN KEY (owner_id) REFERENCES users (id) ON DELETE SET NULL;
CREATE INDEX idx_sync_receipts_owner ON sync_receipts (owner_id);

-- Backfill : le proprietaire d'un receipt est le createur de la soumission liee.
UPDATE sync_receipts r SET owner_id = s.created_by FROM submissions s WHERE r.submission_id = s.id AND r.owner_id IS NULL;

-- Backfill des appareils connus : un proprietaire deterministe par device.
INSERT INTO sync_devices (device_id, owner_id, created_at, last_seen_at)
SELECT d.device_id, d.owner_id, d.first_at, d.last_at
FROM (
    SELECT r.device_id,
           s.created_by AS owner_id,
           min(r.created_at) OVER (PARTITION BY r.device_id) AS first_at,
           max(r.created_at) OVER (PARTITION BY r.device_id) AS last_at,
           row_number() OVER (PARTITION BY r.device_id ORDER BY r.created_at) AS rn
    FROM sync_receipts r
    JOIN submissions s ON s.id = r.submission_id
    WHERE r.device_id IS NOT NULL AND s.created_by IS NOT NULL
) d
WHERE d.rn = 1
ON CONFLICT (device_id) DO NOTHING;

-- 4. Imports CSV/Excel : historique, rapport d'erreurs, idempotence par empreinte.
-- Table dediee M4 : la table import_jobs de M11 (V36) reste reservee aux imports transversaux.
CREATE TABLE collection_import_jobs (
    id UUID NOT NULL,
    file_sha256 VARCHAR(64) NOT NULL,
    filename VARCHAR(255) NOT NULL,
    form_id UUID NOT NULL,
    project_id UUID NOT NULL,
    status VARCHAR(20) NOT NULL,
    total_rows INTEGER NOT NULL DEFAULT 0,
    imported_rows INTEGER NOT NULL DEFAULT 0,
    duplicate_rows INTEGER NOT NULL DEFAULT 0,
    error_rows INTEGER NOT NULL DEFAULT 0,
    errors_json TEXT,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    finished_at TIMESTAMPTZ,
    CONSTRAINT pk_collection_import_jobs PRIMARY KEY (id),
    CONSTRAINT fk_collection_import_jobs_form FOREIGN KEY (form_id) REFERENCES forms (id) ON DELETE CASCADE,
    CONSTRAINT fk_collection_import_jobs_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_collection_import_jobs_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_collection_import_jobs_status CHECK (status IN ('COMPLETED','FAILED')),
    CONSTRAINT ux_collection_import_jobs_sha_form_owner UNIQUE (file_sha256, form_id, created_by)
);
CREATE INDEX idx_collection_import_jobs_project ON collection_import_jobs (project_id);
CREATE INDEX idx_collection_import_jobs_created_by ON collection_import_jobs (created_by);

-- 5. Permission de lecture/telechargement des pieces jointes.
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), 'attachment:read', 'attachment', 'read', 'Consulter et telecharger les pieces jointes', now()
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = 'attachment:read');

-- ADMIN reste strictement technique (V52) : la lecture des pieces jointes est un droit metier.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'attachment:read'
WHERE r.code IN ('DIR','COORD','CP','SE','SUP','AGENT','FIN')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
