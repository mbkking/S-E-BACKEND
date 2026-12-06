-- V61 : permissions complementaires M7 et mappings des profils operationnels.
--
-- V29 reste la reference historique. Cette migration ajoute uniquement les
-- droits necessaires au workflow final (affectation, realisation, validation,
-- suivi des recommandations et exports documentaires). ADMIN reste strictement
-- technique (V52) : aucun droit metier M7 ne lui est accorde.

-- 1. Catalogue complementaire -------------------------------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
    ('evaluation:start',              'evaluation',             'start',      'Demarrer la realisation d une evaluation'),
    ('evaluation:assign',             'evaluation',             'assign',     'Affecter les evaluateurs d une evaluation'),
    ('evaluation:reject',             'evaluation',             'reject',     'Retourner une evaluation soumise pour correction'),
    ('evaluation:history:read',       'evaluation',             'history_read', 'Consulter l historique du workflow d evaluation'),
    ('evaluation_report:read',        'evaluation_report',      'read',       'Consulter les versions du rapport d evaluation'),
    ('evaluation_question:read',      'evaluation_question',    'read',       'Consulter les questions d evaluation'),
    ('evaluation_question:update',    'evaluation_question',    'update',     'Modifier les questions d evaluation'),
    ('evaluation_question:delete',    'evaluation_question',    'delete',     'Supprimer les questions d evaluation'),
    ('evaluation_question:respond',   'evaluation_question',    'respond',    'Repondre aux questions d evaluation'),
    ('evaluation_method:read',        'evaluation_method',      'read',       'Consulter les methodes d evaluation'),
    ('evaluation_method:update',      'evaluation_method',      'update',     'Modifier les methodes d evaluation'),
    ('evaluation_method:delete',      'evaluation_method',      'delete',     'Supprimer les methodes d evaluation'),
    ('evaluation_finding:read',       'evaluation_finding',     'read',       'Consulter les constats d evaluation'),
    ('evaluation_finding:update',     'evaluation_finding',     'update',     'Modifier les constats d evaluation'),
    ('evaluation_finding:delete',     'evaluation_finding',     'delete',     'Supprimer les constats d evaluation'),
    ('evaluation_evidence:read',      'evaluation_evidence',    'read',       'Consulter les preuves des constats'),
    ('evaluation_evidence:delete',    'evaluation_evidence',    'delete',     'Supprimer les preuves des constats'),
    ('recommendation:implement',      'recommendation',         'implement',  'Marquer une recommandation comme mise en oeuvre'),
    ('recommendation:close',          'recommendation',         'close',      'Cloturer une recommandation verifiee'),
    ('recommendation:cancel',         'recommendation',         'cancel',     'Annuler une recommandation avec motif')
) AS v(code, resource, action, description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code = v.code);

-- 2. Droits de lecture M7 -----------------------------------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'evaluation:read', 'evaluation:history:read', 'evaluation_report:read',
    'evaluation_criterion:read', 'evaluation_question:read', 'evaluation_method:read',
    'evaluation_finding:read', 'evaluation_evidence:read', 'recommendation:read'
)
WHERE r.code IN ('DIR','COORD','CP','SE','SUP')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 3. Planification et realisation (SE / COORD, CP pour le terrain) -----------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'evaluation:create', 'evaluation:update', 'evaluation:start', 'evaluation:submit',
    'evaluation:reject', 'evaluation:assign',
    'evaluation_criterion:create', 'evaluation_criterion:update',
    'evaluation_question:create', 'evaluation_question:update', 'evaluation_question:delete',
    'evaluation_question:respond',
    'evaluation_method:create', 'evaluation_method:update', 'evaluation_method:delete',
    'evaluation_finding:create', 'evaluation_finding:update', 'evaluation_finding:delete',
    'evaluation_evidence:create', 'evaluation_evidence:delete'
)
WHERE r.code IN ('SE','COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 4. Validation, publication et export (SE / COORD / DIR) ---------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('evaluation:approve','evaluation:reject','evaluation:publish','evaluation:export')
WHERE r.code IN ('SE','COORD','DIR')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 5. Affectation d'equipe ouverte au chef de projet ---------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('evaluation:assign','evaluation:start')
WHERE r.code = 'CP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 6. Reponse aux questions et suivi des recommandations ----------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'evaluation_question:respond', 'recommendation:create', 'recommendation:update',
    'recommendation:assign', 'recommendation:progress', 'recommendation:implement'
)
WHERE r.code IN ('CP','COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('recommendation:progress')
WHERE r.code = 'COORD'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 7. Verification et cloture : encadrement suivi-evaluation / coordination ----
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('recommendation:verify','recommendation:close')
WHERE r.code IN ('SE','COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('recommendation:cancel')
WHERE r.code IN ('SE','COORD')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 8. Retrait des droits de gestion pour les profils strictement lecture ------
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id AND rp.permission_id = p.id
  AND r.code IN ('DIR','SUP')
  AND p.code IN (
      'evaluation:create','evaluation:update','evaluation:start','evaluation:submit',
      'evaluation:assign',
      'evaluation_criterion:create','evaluation_criterion:update',
      'evaluation_question:create','evaluation_question:update','evaluation_question:delete',
      'evaluation_question:respond',
      'evaluation_method:create','evaluation_method:update','evaluation_method:delete',
      'evaluation_finding:create','evaluation_finding:update','evaluation_finding:delete',
      'evaluation_evidence:create','evaluation_evidence:delete',
      'recommendation:create','recommendation:update','recommendation:assign',
      'recommendation:progress','recommendation:implement','recommendation:verify',
      'recommendation:close','recommendation:cancel'
  );

-- 9. Index de support des decisions d'autorisation par role -------------------
CREATE INDEX IF NOT EXISTS idx_role_permissions_role_permission
    ON role_permissions(role_id, permission_id);
