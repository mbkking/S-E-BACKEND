-- Script SQL V13__seed_system_roles.sql du socle S&E.
INSERT INTO roles (id, code, name, description, system, created_at, updated_at, version) VALUES
    (gen_random_uuid(), 'ADMIN', 'Administrateur', 'Administration technique du socle, sans acces metier nominatif', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'DIR',   'Direction',      'Direction et pilotage strategique', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'COORD', 'Coordinateur',   'Coordination des projets et des equipes', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'CP',    'Chef de projet', 'Pilotage d un projet', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'SE',    'Responsable suivi-evaluation', 'Suivi et evaluation', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'SUP',   'Superviseur',    'Supervision des activites de terrain', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'AGENT', 'Agent de terrain', 'Collecte et saisie de terrain', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'FIN',   'Finance',        'Suivi financier et budgetaire', TRUE, now(), now(), 0),
    (gen_random_uuid(), 'BAIL',  'Bailleur / partenaire', 'Bailleur ou partenaire, acces partage a definir', TRUE, now(), now(), 0);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
CROSS JOIN permissions p
WHERE r.code = 'ADMIN';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'reference:read',
    'project:read_metadata',
    'notification:read_own',
    'session:read_own',
    'session:revoke_own',
    'mfa:manage_own'
)
WHERE r.code = 'DIR';

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'reference:read',
    'project:read_metadata',
    'notification:read_own',
    'session:read_own',
    'session:revoke_own',
    'mfa:manage_own'
)
WHERE r.code IN ('COORD', 'CP', 'SE', 'SUP', 'AGENT', 'FIN');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'reference:read',
    'notification:read_own',
    'session:read_own',
    'session:revoke_own',
    'mfa:manage_own'
)
WHERE r.code = 'BAIL';

COMMENT ON TABLE roles IS 'Roles systeme du socle, seedes par V13 ; codes stables B-13';
