-- Script SQL V21__seed_m3_indicator_permissions.sql du module M3 Indicateurs.
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
 ('indicator:read','indicator','read','Consulter les indicateurs'),
 ('indicator:create','indicator','create','Creer un indicateur'),
 ('indicator:update','indicator','update','Modifier un indicateur'),
 ('indicator:manage_targets','indicator','manage_targets','Gerer les cibles indicateur'),
 ('indicator:manage_disaggregations','indicator','manage_disaggregations','Gerer les desagregations'),
 ('indicator:create_realisation','indicator','create_realisation','Saisir une realisation'),
 ('indicator:validate_realisation','indicator','validate_realisation','Valider ou rejeter une realisation'),
 ('indicator:recalculate','indicator','recalculate','Recalculer un indicateur'),
 ('indicator:export','indicator','export','Exporter un indicateur')
) AS v(code,resource,action,description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code=v.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.code LIKE 'indicator:%'
WHERE r.code='ADMIN' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.code IN ('indicator:read','indicator:create','indicator:update','indicator:manage_targets','indicator:manage_disaggregations','indicator:create_realisation','indicator:validate_realisation','indicator:recalculate','indicator:export')
WHERE r.code='SE' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.code IN ('indicator:read','indicator:manage_targets','indicator:export')
WHERE r.code IN ('CP','COORD','DIR') AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);
