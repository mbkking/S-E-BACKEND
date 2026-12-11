-- V86: platform admin base (SaaS BINOV console)

INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, 'platform', v.action, v.description, now()
FROM (VALUES
  ('platform:client:read', 'client_read', 'Lire les clients plateforme'),
  ('platform:client:write', 'client_write', 'Gerer les clients plateforme'),
  ('platform:license:read', 'license_read', 'Lire les licences plateforme'),
  ('platform:license:write', 'license_write', 'Gerer les licences plateforme'),
  ('platform:module:read', 'module_read', 'Lire le catalogue modules plateforme'),
  ('platform:module:write', 'module_write', 'Gerer le catalogue modules plateforme'),
  ('platform:team:read', 'team_read', 'Lire equipe plateforme'),
  ('platform:team:write', 'team_write', 'Gerer equipe plateforme'),
  ('platform:invitation:read', 'invitation_read', 'Lire invitations plateforme'),
  ('platform:invitation:write', 'invitation_write', 'Gerer invitations plateforme')
) AS v(code, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

INSERT INTO organizations (id, code, name, active, created_at, updated_at, version)
SELECT '00000000-0000-0000-0000-000000000001', 'BINOV_PLATFORM', 'BINOV Platform', TRUE, now(), now(), 0
WHERE NOT EXISTS (SELECT 1 FROM organizations o WHERE o.code = 'BINOV_PLATFORM');

INSERT INTO roles (id, organization_id, code, name, description, system, created_at, updated_at, version)
SELECT '00000000-0000-0000-0000-0000000000b1', o.id, 'PLATFORM_ADMIN', 'Administrateur plateforme BINOV', 'Administration SaaS BINOV', TRUE, now(), now(), 0
FROM organizations o
WHERE o.code = 'BINOV_PLATFORM'
  AND NOT EXISTS (SELECT 1 FROM roles r WHERE r.code = 'PLATFORM_ADMIN' AND r.organization_id = o.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN organizations o ON o.id = r.organization_id AND o.code = 'BINOV_PLATFORM'
JOIN permissions p ON p.code LIKE 'platform:%'
WHERE r.code = 'PLATFORM_ADMIN'
  AND NOT EXISTS (
    SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id
  );
