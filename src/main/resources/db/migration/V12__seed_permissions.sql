-- V12 : catalogue initial des permissions du socle (Module 0).
-- Donnees de reference versionnees ; toute evolution passe par une nouvelle migration.
-- Source : docs/cadrage/MODULE_0_CADRAGE.md section 3.2.

INSERT INTO permissions (id, code, resource, action, description, created_at) VALUES
    (gen_random_uuid(), 'user:read',           'user',         'read',               'Consulter les utilisateurs', now()),
    (gen_random_uuid(), 'user:create',         'user',         'create',             'Creer un utilisateur', now()),
    (gen_random_uuid(), 'user:update',         'user',         'update',             'Modifier un utilisateur', now()),
    (gen_random_uuid(), 'user:activate',       'user',         'activate',           'Activer un utilisateur', now()),
    (gen_random_uuid(), 'user:deactivate',     'user',         'deactivate',         'Desactiver un utilisateur', now()),
    (gen_random_uuid(), 'user:unlock',         'user',         'unlock',             'Deverrouiller un utilisateur', now()),
    (gen_random_uuid(), 'user:assign_role',    'user',         'assign_role',        'Affecter un role a un utilisateur', now()),
    (gen_random_uuid(), 'user:revoke_role',    'user',         'revoke_role',        'Retirer un role a un utilisateur', now()),
    (gen_random_uuid(), 'role:read',           'role',         'read',               'Consulter les roles', now()),
    (gen_random_uuid(), 'role:create',         'role',         'create',             'Creer un role', now()),
    (gen_random_uuid(), 'role:update',         'role',         'update',             'Modifier un role', now()),
    (gen_random_uuid(), 'role:update_permissions', 'role',     'update_permissions', 'Modifier les permissions d un role', now()),
    (gen_random_uuid(), 'permission:read',     'permission',   'read',               'Consulter le catalogue des permissions', now()),
    (gen_random_uuid(), 'audit:read',          'audit',        'read',               'Consulter le journal d audit', now()),
    (gen_random_uuid(), 'reference:read',      'reference',    'read',               'Consulter les referentiels', now()),
    (gen_random_uuid(), 'reference:manage',    'reference',    'manage',             'Administrer les referentiels', now()),
    (gen_random_uuid(), 'project:read_metadata', 'project',    'read_metadata',      'Lire les metadonnees minimales de projet', now()),
    (gen_random_uuid(), 'settings:read',       'settings',     'read',               'Consulter les parametres applicatifs', now()),
    (gen_random_uuid(), 'settings:update',     'settings',     'update',             'Modifier les parametres applicatifs', now()),
    (gen_random_uuid(), 'notification:read_own', 'notification', 'read_own',         'Consulter ses propres notifications', now()),
    (gen_random_uuid(), 'session:read_own',    'session',      'read_own',           'Consulter ses propres sessions', now()),
    (gen_random_uuid(), 'session:revoke_own',  'session',      'revoke_own',         'Revoquer ses propres sessions', now()),
    (gen_random_uuid(), 'mfa:manage_own',      'mfa',          'manage_own',         'Gerer sa propre MFA (P1)', now());

COMMENT ON TABLE permissions IS 'Catalogue de permissions du socle, seede par V12';
