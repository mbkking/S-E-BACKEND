-- V76 : droits de lecture et d'import de la collecte (retours d'integration B41, B44).
--
-- 1. B41 : l'agent lit ses propres collectes (creees par lui ou qui lui sont confiees)
--    pour rouvrir un brouillon ou corriger une collecte renvoyee. Nouveau droit
--    submission:read_own ; le filtre "propres collectes" est applique par le service.
-- 2. B41 : la coordination de projet, la coordination et la direction consultent les
--    formulaires et les collectes de leur perimetre (module visible pour eux).
-- 3. B44 : la coordination de projet et la coordination importent des collectes
--    (Kobo, ODK, tableurs). La validation finale reste faite par un autre que l'importateur.
--
-- Migration additive : aucun droit existant n'est retire.

-- 1. Lecture de ses propres collectes ------------------------------------------
INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), 'submission:read_own', 'Lire ses propres collectes', 'submission', 'read_own', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'submission:read_own');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'submission:read_own'
WHERE r.code = 'AGENT'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 2. Consultation des formulaires et collectes ---------------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('form:read', 'submission:read', 'attachment:read')
WHERE r.code IN ('CP', 'COORD', 'COORD_BIS', 'DIR')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 3. Import de collectes -------------------------------------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('import:collections', 'import:read')
WHERE r.code IN ('CP', 'COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
