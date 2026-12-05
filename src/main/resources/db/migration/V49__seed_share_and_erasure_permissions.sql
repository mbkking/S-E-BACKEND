-- Migration V49 : permissions manquantes project:manage (partages projet A1.2) et user:manage (effacement RGPD A1.7).
INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), 'project:manage', 'Gerer les partages et parametres de gestion du projet', 'project', 'manage', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'project:manage');

INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), 'user:manage', 'Gerer les demandes d effacement/anonymisation', 'user', 'manage', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'user:manage');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'project:manage'
WHERE r.code IN ('ADMIN','DIR','COORD','CP')
AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code = 'user:manage'
WHERE r.code = 'ADMIN'
AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
