-- Script SQL V19__seed_m2_logframe_permissions.sql du module M2 Cadre logique.
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('logframe:read',     'logframe', 'read',     'Consulter les cadres logiques'),
    ('logframe:create',   'logframe', 'create',   'Creer un cadre logique'),
    ('logframe:update',   'logframe', 'update',   'Modifier un cadre logique brouillon'),
    ('logframe:validate', 'logframe', 'validate', 'Valider un cadre logique'),
    ('logframe:publish',  'logframe', 'publish',  'Publier un cadre logique')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code LIKE 'logframe:%'
WHERE r.code = 'ADMIN' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('logframe:read','logframe:create','logframe:update','logframe:validate','logframe:publish')
WHERE r.code = 'SE' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('logframe:read','logframe:publish')
WHERE r.code IN ('DIR','COORD') AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r JOIN permissions p ON p.code IN ('logframe:read')
WHERE r.code = 'CP' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);
