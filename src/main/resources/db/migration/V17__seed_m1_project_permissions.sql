-- Script SQL V17__seed_m1_project_permissions.sql du module M1 Projets et programmes.
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('project:read',             'project', 'read',             'Consulter les projets'),
    ('project:create',           'project', 'create',           'Creer un projet'),
    ('project:update',           'project', 'update',           'Modifier un projet'),
    ('project:submit',           'project', 'submit',           'Soumettre un projet'),
    ('project:approve',          'project', 'approve',          'Approuver un projet'),
    ('project:suspend',          'project', 'suspend',          'Suspendre ou reprendre un projet'),
    ('project:close',            'project', 'close',            'Cloturer un projet'),
    ('project:manage_team',      'project', 'manage_team',      'Gerer l equipe projet'),
    ('project:manage_structure', 'project', 'manage_structure', 'Gerer structure, calendrier et objectifs projet')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code LIKE 'project:%'
WHERE r.code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('project:read','project:approve','project:suspend','project:close')
WHERE r.code = 'DIR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('project:read','project:create','project:update','project:submit','project:suspend','project:close','project:manage_team','project:manage_structure')
WHERE r.code = 'COORD'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('project:read','project:create','project:update','project:submit','project:close','project:manage_team','project:manage_structure')
WHERE r.code = 'CP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('project:read','project:manage_structure')
WHERE r.code = 'SE'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('project:read','project:manage_team')
WHERE r.code = 'SUP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('project:read')
WHERE r.code IN ('AGENT','FIN','BAIL')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
