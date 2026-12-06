-- Script SQL V57__finalize_m5_execution_actions_correctives.sql : finalisation M5.
-- Corrections M5-FINAL (2026-12-06) : suivi terrain complet des activites, missions,
-- ecarts/retards et actions correctives. Migration strictement additive
-- (V24/V25 non modifiees).

-- 1. Activites : zone, dates reelles, justificatifs, blocage.
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS zone_id UUID;
ALTER TABLE project_activities ADD CONSTRAINT fk_project_activities_zone FOREIGN KEY (zone_id) REFERENCES project_zones(id) ON DELETE SET NULL;
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS actual_start_date DATE;
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS actual_end_date DATE;
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS evidence_document_ids JSONB;
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS blocked BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE project_activities ADD COLUMN IF NOT EXISTS blocked_reason TEXT;
ALTER TABLE project_activities ADD CONSTRAINT ck_project_activities_actual_dates
    CHECK (actual_end_date IS NULL OR actual_start_date IS NULL OR actual_end_date >= actual_start_date);
CREATE INDEX IF NOT EXISTS idx_project_activities_zone ON project_activities(zone_id);

-- 2. Avancements : tracabilite de la soumission et des decisions.
ALTER TABLE activity_progress ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMPTZ;
ALTER TABLE activity_progress ADD COLUMN IF NOT EXISTS decision_comment TEXT;

-- 3. Actions correctives : cause, lien evaluation, avancement, preuve et verification.
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS cause TEXT;
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS recommendation_id UUID;
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS progress_percent INT NOT NULL DEFAULT 0;
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS evidence_document_ids JSONB;
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS verified_by UUID;
ALTER TABLE corrective_actions ADD CONSTRAINT fk_corrective_actions_verified_by FOREIGN KEY (verified_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS verified_at TIMESTAMPTZ;
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS verification_comment TEXT;
ALTER TABLE corrective_actions ADD COLUMN IF NOT EXISTS closed_by UUID;
ALTER TABLE corrective_actions ADD CONSTRAINT fk_corrective_actions_closed_by FOREIGN KEY (closed_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE corrective_actions ADD CONSTRAINT ck_corrective_actions_progress_percent
    CHECK (progress_percent >= 0 AND progress_percent <= 100);
CREATE INDEX IF NOT EXISTS idx_corrective_actions_recommendation ON corrective_actions(recommendation_id);

-- 4. Historique des actions correctives : type de transition et preuves.
ALTER TABLE corrective_action_updates ADD COLUMN IF NOT EXISTS update_type VARCHAR(30);
ALTER TABLE corrective_action_updates ADD COLUMN IF NOT EXISTS evidence_document_ids JSONB;
ALTER TABLE corrective_action_updates ADD CONSTRAINT ck_corrective_action_updates_type
    CHECK (update_type IS NULL OR update_type IN ('CREATED','UPDATED','ASSIGNED','PROGRESS','VERIFIED','CLOSED','CANCELLED'));

-- 5. Missions terrain : zone, responsable, equipe, programme, constats, preuves,
--    dates reelles et validation.
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS zone_id UUID;
ALTER TABLE field_missions ADD CONSTRAINT fk_field_missions_zone FOREIGN KEY (zone_id) REFERENCES project_zones(id) ON DELETE SET NULL;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS responsible_user_id UUID;
ALTER TABLE field_missions ADD CONSTRAINT fk_field_missions_responsible FOREIGN KEY (responsible_user_id) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS team_user_ids JSONB;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS program TEXT;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS findings TEXT;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS evidence_document_ids JSONB;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS actual_start TIMESTAMPTZ;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS actual_end TIMESTAMPTZ;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS validated_by UUID;
ALTER TABLE field_missions ADD CONSTRAINT fk_field_missions_validated_by FOREIGN KEY (validated_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS validated_at TIMESTAMPTZ;
ALTER TABLE field_missions ADD COLUMN IF NOT EXISTS validation_comment TEXT;
ALTER TABLE field_missions ADD CONSTRAINT ck_field_missions_status
    CHECK (status IN ('PLANNED','IN_PROGRESS','DONE','VALIDATED','CANCELLED'));
ALTER TABLE field_missions ADD CONSTRAINT ck_field_missions_actual_dates
    CHECK (actual_end IS NULL OR actual_start IS NULL OR actual_end >= actual_start);
CREATE INDEX IF NOT EXISTS idx_field_missions_zone ON field_missions(zone_id);
CREATE INDEX IF NOT EXISTS idx_field_missions_responsible ON field_missions(responsible_user_id);

-- 6. Permissions M5-FINAL : missions terrain et verification des actions correctives.
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('field_mission:read', 'field_mission', 'read', 'Consulter les missions terrain'),
    ('field_mission:create', 'field_mission', 'create', 'Creer une mission terrain'),
    ('field_mission:update', 'field_mission', 'update', 'Modifier une mission terrain'),
    ('field_mission:validate', 'field_mission', 'validate', 'Valider une mission terrain'),
    ('corrective_action:verify', 'corrective_action', 'verify', 'Verifier une action corrective')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- 7. Affectations des nouvelles permissions (jamais ADMIN : strictement technique, V52).
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('field_mission:read','field_mission:create','field_mission:update','field_mission:validate','corrective_action:verify')
WHERE r.code IN ('DIR','COORD','CP','SE','SUP','AGENT','FIN')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- Retrait des droits de gestion de mission pour les roles purement lecture (FIN, SE, AGENT)
-- afin de respecter le moindre privilege : ils conservent la lecture.
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id AND rp.permission_id = p.id
  AND r.code IN ('FIN','SE','AGENT')
  AND p.code IN ('field_mission:create','field_mission:update','field_mission:validate');

-- La verification des actions correctives reste reservee aux encadrants.
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id AND rp.permission_id = p.id
  AND r.code IN ('SE','SUP','AGENT','FIN')
  AND p.code = 'corrective_action:verify';
