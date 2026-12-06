-- V65 : permissions complementaires M9 et mappings des profils operationnels.
--
-- V33 reste la reference historique. Cette migration ajoute uniquement les
-- droits necessaires a la finalisation : historique, statut, verification de
-- mesure et evaluation du risque residuel. ADMIN reste strictement technique
-- (V52) : aucun droit metier M9.

-- 1. Catalogue complementaire -------------------------------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('risk:history:read',     'risk',        'history_read',    'Consulter l historique des risques'),
    ('risk:status:update',    'risk',        'status_update',   'Modifier le statut d un risque'),
    ('risk:verify_mitigation','risk',       'verify_mitigation','Verifier une mesure d atenuation'),
    ('risk:assess_residual',  'risk',        'assess_residual', 'Evaluer le risque residuel')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- 2. Garde-fou : ADMIN ne recoit jamais les droits metier M9 -------------------
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id AND rp.permission_id = p.id
  AND r.code = 'ADMIN'
  AND p.code IN (
      'risk:read', 'risk:create', 'risk:update', 'risk:assess', 'risk:mitigate', 'risk:close',
      'risk:heatmap', 'risk:history:read', 'risk:status:update', 'risk:verify_mitigation', 'risk:assess_residual'
  );

-- 3. Lecture direction / coordination : vue d ensemble -------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('risk:read', 'risk:heatmap')
WHERE r.code = 'DIR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'risk:read', 'risk:heatmap', 'risk:create', 'risk:update', 'risk:assess', 'risk:mitigate',
    'risk:status:update', 'risk:history:read', 'risk:assess_residual'
)
WHERE r.code = 'COORD'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 4. Chef de projet : gestion terrain dans le perimetre projet -----------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'risk:read', 'risk:create', 'risk:update', 'risk:assess', 'risk:mitigate', 'risk:close',
    'risk:status:update', 'risk:history:read', 'risk:verify_mitigation'
)
WHERE r.code = 'CP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 5. Suivi-evaluation et supervision : suivi complet --------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'risk:read', 'risk:assess', 'risk:mitigate', 'risk:status:update', 'risk:history:read',
    'risk:verify_mitigation', 'risk:assess_residual'
)
WHERE r.code = 'SE'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 6. Supervision : vue d ensemble et residuel ---------------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('risk:read', 'risk:heatmap', 'risk:assess_residual')
WHERE r.code = 'SUP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 7. Agent de terrain : lecture dans le perimetre ---------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'risk:read'
WHERE r.code = 'AGENT'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 8. Index de support des decisions d'autorisation ---------------------------
CREATE INDEX IF NOT EXISTS idx_role_permissions_role_permission
    ON role_permissions(role_id, permission_id);
