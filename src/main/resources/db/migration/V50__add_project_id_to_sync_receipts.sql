-- Script SQL V50__add_project_id_to_sync_receipts.sql : perimetre projet des receipts de synchronisation.
-- Correction M4-A2 (audit M4) : GET /api/v1/sync/status doit filtrer les receipts par perimetre
-- (anti-IDOR, cadrage "Agent propriétaire" M4-V04) ; la colonne permet aussi de verifier le
-- perimetre d un receipt sans submission (REJECTED/CONFLICT).
ALTER TABLE sync_receipts ADD COLUMN project_id UUID;
ALTER TABLE sync_receipts ADD CONSTRAINT fk_sync_receipts_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE SET NULL;
CREATE INDEX idx_sync_receipts_project ON sync_receipts (project_id);
-- Backfill : les receipts lies a une soumission heritent du perimetre projet de la soumission.
UPDATE sync_receipts r SET project_id = s.project_id FROM submissions s WHERE r.submission_id = s.id AND r.project_id IS NULL;
