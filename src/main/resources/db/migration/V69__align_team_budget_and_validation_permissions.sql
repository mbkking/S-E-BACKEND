-- V69 : alignement des droits projet/finances/validation (topo frontend, lot 2).
--
-- 1. B12 : la direction et la coordination lisent le budget du projet.
--    L'ecriture reste portee par budget:manage (FIN et ADMIN technique).
-- 2. B20 : la direction et la coordination valident un cadre logique soumis
--    (deja accorde par V54, rappel idempotent). La saisie reste portee par SE.
-- 3. B30 : la coordination saisit et valide les avancements d'activite dans
--    son perimetre. SUP et CP conservent leurs droits.
--
-- Migration additive : aucun droit existant n'est retire.

-- 1. Lecture du budget pour DIR et COORD -------------------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'budget:read'
WHERE r.code IN ('DIR', 'COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 2. Validation du cadre logique pour DIR et COORD ---------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'logframe:validate'
WHERE r.code IN ('DIR', 'COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 3. Saisie et validation des avancements pour COORD -------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('progress:create', 'progress:validate')
WHERE r.code = 'COORD'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
