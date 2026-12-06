-- V67 : permissions complementaires M10 et mappings des profils operationnels.
--
-- V35 reste la reference historique. Cette migration ajoute uniquement les
-- droits necessaires a la finalisation : previsualisation documentaire et
-- acces operationnel aux documents (lecture/previsualisation/creation/
-- telechargement/archivage/integrite). ADMIN reste strictement technique (V52)
-- : aucun droit metier M10.

-- 1. Catalogue complementaire -------------------------------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('document:preview', 'document', 'preview', 'Previsualiser un document')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- 2. Consultation direction / coordination : vue d ensemble + previsualisation
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('document:read', 'document:preview', 'document:create', 'document:download', 'document:archive', 'document:integrity')
WHERE r.code = 'DIR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 3. Chef de projet / coordination : gestion terrain dans le perimetre projet
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('document:read', 'document:preview', 'document:create', 'document:update', 'document:download', 'document:archive', 'document:integrity')
WHERE r.code = 'CP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 4. Suivi-evaluation : suivi complet
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('document:read', 'document:preview', 'document:create', 'document:update', 'document:download', 'document:archive', 'document:integrity', 'document:read_sensitive')
WHERE r.code = 'SE'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 5. Supervision : vue d ensemble, previsualisation, creation et archivage
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('document:read', 'document:preview', 'document:create', 'document:download', 'document:archive', 'document:integrity')
WHERE r.code = 'SUP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 6. Agent de terrain : consultation, creation et telechargement (pas previsualisation)
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('document:read', 'document:create', 'document:download')
WHERE r.code = 'AGENT'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 7. Coordination operationnelle : lecture, previsualisation, creation, telechargement.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('document:read', 'document:preview', 'document:create', 'document:download', 'document:archive', 'document:integrity')
WHERE r.code = 'COORD'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
