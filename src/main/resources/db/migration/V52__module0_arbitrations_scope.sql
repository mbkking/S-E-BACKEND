-- V52 : arbitrages de finalisation du Module 0 (2026-12-05).
--
-- 1. ADMIN devient strictement technique : il conserve uniquement le catalogue
--    d'administration technique (utilisateurs, roles, permissions, parametres,
--    audit, referentiels, metadonnees minimales de projet, notifications,
--    sessions, MFA, imports/exports techniques). Toutes les permissions metier
--    (projets, activites, budgets, indicateurs, logframes, execution, formulaires,
--    soumissions, beneficiaires, menages, interventions, documents, evaluation,
--    risques, partenaires, tableaux de bord, rapports) sont retirees.
--    `project:read_metadata` est la seule exception projet (B-09).
--
-- 2. Les ecritures metier ADMIN sur beneficiaires, menages et documents sont
--    retirees (arbitrage 2), y compris les acces indirects aux donnees
--    nominatives (doublons, statistiques, interventions, documents).
--
-- 3. Le role DIR recoit `audit:read`, porte sur sa propre organisation.
--    ADMIN recoit `audit:read_all` pour la consultation technique globale.
--
-- 4. BAIL ne recoit plus `project:read` : aucun acces automatique aux projets
--    tant que le partage bailleurs/partenaires (A1.2) n'est pas defini.
--
-- 5. `audit_events.organization_id` permet de filtrer le journal par
--    organisation. Les evenements existants sont rattaches a l'organisation de
--    leur acteur (backfill controle, trigger d'immuabilite temporairement leve).

-- 1. Catalogue technique strict pour ADMIN -----------------------------------
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.code = 'ADMIN'
  AND p.code NOT IN (
      'user:read',
      'user:create',
      'user:update',
      'user:activate',
      'user:deactivate',
      'user:unlock',
      'user:assign_role',
      'user:revoke_role',
      'user:manage',
      'role:create',
      'role:read',
      'role:update',
      'role:update_permissions',
      'permission:read',
      'setting:read',
      'setting:update',
      'settings:read',
      'settings:update',
      'audit:read',
      'audit:read_all',
      'reference:read',
      'reference:manage',
      'project:read_metadata',
      'notification:manage',
      'notification:read_own',
      'session:read_own',
      'session:revoke_own',
      'mfa:manage_own',
      'import:read',
      'import:project',
      'import:beneficiary',
      'import:collections',
      'import:indicator',
      'export:read'
  );

-- 2. Journal d'audit : portee globale technique pour ADMIN -------------------
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), 'audit:read_all', 'audit', 'read_all',
       'Consulter le journal d audit de toutes les organisations (technique)', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'audit:read_all');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('audit:read', 'audit:read_all')
WHERE r.code = 'ADMIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'audit:read'
WHERE r.code = 'DIR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 3. BAIL : aucun acces automatique aux projets -------------------------------
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.code = 'BAIL'
  AND p.code IN ('project:read', 'project:read_metadata');

-- 4. Journal d'audit : rattachement a l'organisation ---------------------------
ALTER TABLE audit_events ADD COLUMN organization_id UUID REFERENCES organizations(id);

ALTER TABLE audit_events DISABLE TRIGGER trg_audit_events_no_update;

UPDATE audit_events e
SET organization_id = u.organization_id
FROM users u
WHERE e.actor_id = u.id
  AND e.organization_id IS NULL;

ALTER TABLE audit_events ENABLE TRIGGER trg_audit_events_no_update;

CREATE INDEX idx_audit_events_organization ON audit_events (organization_id, occurred_at DESC);

COMMENT ON COLUMN audit_events.organization_id IS
    'Organisation de l acteur ; filtre de consultation pour les roles non globaux (DIR)';
