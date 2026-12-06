-- V63 : permissions complementaires M8 et mappings des profils operationnels.
--
-- V31 reste la reference historique. Cette migration ajoute uniquement les
-- droits necessaires a la finalisation : historique, statut, donnees sensibles,
-- export, fusion, inscriptions projet et workflow intervention (soumission /
-- rejet). ADMIN reste strictement technique (V52) : aucun droit metier M8.

-- 1. Catalogue complementaire -------------------------------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('beneficiary:history:read',   'beneficiary',          'history_read',  'Consulter l historique d un beneficiaire'),
    ('beneficiary:status:update',  'beneficiary',          'status_update', 'Modifier le statut d un beneficiaire'),
    ('beneficiary:read_sensitive', 'beneficiary',          'read_sensitive','Consulter les donnees sensibles d un beneficiaire'),
    ('beneficiary:export',         'beneficiary',          'export',        'Exporter les beneficiaires'),
    ('beneficiary:merge',          'beneficiary',          'merge',         'Fusionner deux beneficiaires en conservant l historique'),
    ('household:history:read',     'household',            'history_read',  'Consulter l historique d un menage'),
    ('household:status:update',    'household',            'status_update', 'Modifier le statut d un menage'),
    ('household:export',           'household',            'export',        'Exporter les menages'),
    ('beneficiary_project:read',   'beneficiary_project',  'read',          'Consulter les inscriptions projet d un beneficiaire'),
    ('beneficiary_project:update', 'beneficiary_project',  'update',        'Inscrire ou modifier une inscription projet'),
    ('intervention:submit',        'intervention',         'submit',        'Soumettre une intervention pour validation'),
    ('intervention:reject',        'intervention',         'reject',        'Rejeter une intervention soumise pour correction')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- 2. Garde-fou : ADMIN ne recoit jamais les nouveaux droits M8 ----------------
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id AND rp.permission_id = p.id
  AND r.code = 'ADMIN'
  AND p.code IN (
      'beneficiary:history:read', 'beneficiary:status:update', 'beneficiary:read_sensitive',
      'beneficiary:export', 'beneficiary:merge', 'beneficiary:read', 'beneficiary:read_nominative',
      'beneficiary:create', 'beneficiary:update', 'beneficiary:duplicate_check', 'beneficiary:duplicate_resolve',
      'beneficiary:stats_unique', 'household:read', 'household:read_nominative', 'household:create',
      'household:update', 'household:member_manage', 'household:history:read', 'household:status:update',
      'household:export', 'beneficiary_project:read', 'beneficiary_project:update',
      'intervention:read', 'intervention:create', 'intervention:update', 'intervention:validate',
      'intervention:submit', 'intervention:reject'
  );

-- 3. Lecture agregee / pilotage : direction et coordination -------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'beneficiary:read', 'beneficiary:history:read', 'beneficiary:stats_unique', 'beneficiary:export',
    'beneficiary:duplicate_check', 'household:read', 'household:history:read', 'household:export',
    'beneficiary_project:read', 'intervention:read'
)
WHERE r.code = 'DIR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'beneficiary:read', 'beneficiary:read_nominative', 'beneficiary:history:read',
    'beneficiary:stats_unique', 'beneficiary:export', 'beneficiary:duplicate_check',
    'household:read', 'household:read_nominative', 'household:history:read', 'household:export',
    'beneficiary_project:read', 'intervention:read'
)
WHERE r.code = 'COORD'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 4. Chef de projet : gestion terrain dans le perimetre projet ----------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'beneficiary:read', 'beneficiary:read_nominative', 'beneficiary:history:read',
    'beneficiary:create', 'beneficiary:update', 'beneficiary:status:update',
    'beneficiary:duplicate_check', 'beneficiary:export',
    'household:read', 'household:read_nominative', 'household:history:read',
    'household:create', 'household:update', 'household:member_manage', 'household:status:update',
    'household:export', 'beneficiary_project:read', 'beneficiary_project:update',
    'intervention:read', 'intervention:create', 'intervention:update', 'intervention:submit'
)
WHERE r.code = 'CP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 5. Suivi-evaluation et supervision : workflow complet, fusion, sensible -----
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'beneficiary:read', 'beneficiary:read_nominative', 'beneficiary:read_sensitive',
    'beneficiary:history:read', 'beneficiary:status:update', 'beneficiary:stats_unique',
    'beneficiary:export', 'beneficiary:duplicate_check', 'beneficiary:duplicate_resolve',
    'beneficiary:merge',
    'household:read', 'household:read_nominative', 'household:history:read',
    'household:create', 'household:update', 'household:member_manage', 'household:status:update',
    'household:export', 'beneficiary_project:read', 'beneficiary_project:update',
    'intervention:read', 'intervention:create', 'intervention:update',
    'intervention:submit', 'intervention:validate', 'intervention:reject'
)
WHERE r.code IN ('SE', 'SUP')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 6. Agent de terrain : saisie dans son perimetre -----------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'beneficiary:read', 'beneficiary:read_nominative', 'beneficiary:history:read',
    'beneficiary:create', 'beneficiary:update', 'beneficiary:duplicate_check',
    'household:read', 'household:read_nominative', 'household:history:read',
    'household:create', 'household:update', 'household:member_manage',
    'beneficiary_project:read', 'beneficiary_project:update',
    'intervention:read', 'intervention:create', 'intervention:update', 'intervention:submit'
)
WHERE r.code = 'AGENT'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 7. Index de support des decisions d'autorisation ----------------------------
CREATE INDEX IF NOT EXISTS idx_role_permissions_role_permission
    ON role_permissions(role_id, permission_id);

-- 8. Index de lecture des inscriptions et de l historique ---------------------
CREATE INDEX IF NOT EXISTS idx_beneficiary_projects_beneficiary_project
    ON beneficiary_projects(beneficiary_id, project_id);
CREATE INDEX IF NOT EXISTS idx_beneficiary_history_actor
    ON beneficiary_history(actor_id, occurred_at);
