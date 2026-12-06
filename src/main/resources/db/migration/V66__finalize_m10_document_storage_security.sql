-- V66 : finalisation du module M10 (gestion documentaire) : stockage, securite, suivi.
--
-- Migration strictement additive : V34/V35 restent inchanges. Les nouvelles
-- colonnes sont nullables ou pourvues d'un defaut compatible avec les donnees
-- existantes. Les contraintes portent uniquement sur les nouvelles valeurs
-- autorisees par le module finalise.

-- 1. Documents : organisation (anti-fuite inter-tenant), suivi antivirus et fournisseur de stockage.
ALTER TABLE documents ADD COLUMN IF NOT EXISTS organization_id UUID;
ALTER TABLE documents ADD COLUMN IF NOT EXISTS antivirus_status VARCHAR(30) NOT NULL DEFAULT 'PENDING';
ALTER TABLE documents ADD COLUMN IF NOT EXISTS storage_provider VARCHAR(30) NOT NULL DEFAULT 'LOCAL';

UPDATE documents d
SET organization_id = p.organization_id
FROM projects p
WHERE d.project_id = p.id AND d.organization_id IS NULL;

ALTER TABLE documents DROP CONSTRAINT IF EXISTS fk_documents_organization;
ALTER TABLE documents ADD CONSTRAINT fk_documents_organization FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE RESTRICT;

ALTER TABLE documents DROP CONSTRAINT IF EXISTS ck_documents_antivirus;
ALTER TABLE documents ADD CONSTRAINT ck_documents_antivirus CHECK (antivirus_status IS NULL OR antivirus_status IN ('PENDING','CLEAN','SKIPPED','INFECTED','FAILED'));

ALTER TABLE documents DROP CONSTRAINT IF EXISTS ck_documents_storage_provider;
ALTER TABLE documents ADD CONSTRAINT ck_documents_storage_provider CHECK (storage_provider IS NULL OR storage_provider IN ('LOCAL','S3','MINIO'));

-- 2. Index de consultation selon confidentialite / statut / organisation.
CREATE INDEX IF NOT EXISTS idx_documents_confidentiality ON documents(confidentiality);
CREATE INDEX IF NOT EXISTS idx_documents_status ON documents(status);
CREATE INDEX IF NOT EXISTS idx_documents_organization ON documents(organization_id);
