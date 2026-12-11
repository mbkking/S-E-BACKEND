-- V76: roles propres a chaque organisation (isolation multi-ONG)
-- 1) ajoute organization_id aux roles
ALTER TABLE roles ADD COLUMN IF NOT EXISTS organization_id UUID;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_roles_organization') THEN
        ALTER TABLE roles
            ADD CONSTRAINT fk_roles_organization
            FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE RESTRICT;
    END IF;
END $$;

-- 2) pour chaque organisation, cloner les roles systeme manquants
--    (chaque org recoit sa copie des roles standard)
INSERT INTO roles (id, code, name, description, system, created_at, updated_at, version, organization_id)
SELECT gen_random_uuid(), r.code, r.name, r.description, r.system, now(), now(), 0, o.id
FROM roles r
CROSS JOIN organizations o
WHERE r.system = true
  AND r.organization_id IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM roles r2 WHERE r2.organization_id = o.id AND upper(r2.code) = upper(r.code)
  );

-- 3) cloner aussi les roles non-systeme existants pour chaque org qui les utilise via une affectation
INSERT INTO roles (id, code, name, description, system, created_at, updated_at, version, organization_id)
SELECT gen_random_uuid(), r.code, r.name, r.description, r.system, now(), now(), 0, ura.organization_id
FROM roles r
JOIN user_role_assignments ura ON ura.role_id = r.id
WHERE r.organization_id IS NULL
  AND NOT EXISTS (
      SELECT 1 FROM roles r2 WHERE r2.organization_id = ura.organization_id AND upper(r2.code) = upper(r.code)
  )
GROUP BY r.id, r.code, r.name, r.description, r.system, ura.organization_id;

-- 4) copier les permissions des roles source vers les copies org (meme code, source globale)
INSERT INTO role_permissions (role_id, permission_id)
SELECT dst.id, rp.permission_id
FROM roles src
JOIN role_permissions rp ON rp.role_id = src.id
JOIN roles dst ON dst.organization_id IS NOT NULL AND src.organization_id IS NULL AND upper(dst.code) = upper(src.code)
WHERE NOT EXISTS (
    SELECT 1 FROM role_permissions rp2 WHERE rp2.role_id = dst.id AND rp2.permission_id = rp.permission_id
);

-- 5) rebrancher les affectations vers le role de la bonne organisation (meme code)
UPDATE user_role_assignments ura
SET role_id = dst.id
FROM roles src
JOIN roles dst ON dst.organization_id IS NOT NULL AND upper(dst.code) = upper(src.code)
WHERE ura.role_id = src.id
  AND src.organization_id IS NULL
  AND dst.organization_id = ura.organization_id;

-- 6) roles globaux restants sans affectation : si non-systeme, rattacher a la premiere org (fallback) ; si systeme, deja clones
UPDATE roles r
SET organization_id = (SELECT id FROM organizations ORDER BY created_at ASC LIMIT 1)
WHERE r.organization_id IS NULL
  AND r.system = false
  AND NOT EXISTS (SELECT 1 FROM user_role_assignments ura WHERE ura.role_id = r.id);

-- supprimer les roles globaux remplaces par des copies (seulement s'il existe des organisations)
DELETE FROM role_permissions rp
WHERE EXISTS (SELECT 1 FROM organizations)
  AND rp.role_id IN (SELECT id FROM roles WHERE organization_id IS NULL);
DELETE FROM roles r
WHERE EXISTS (SELECT 1 FROM organizations)
  AND r.organization_id IS NULL
  AND NOT EXISTS (SELECT 1 FROM user_role_assignments ura WHERE ura.role_id = r.id);

-- securite: s'il reste des roles globaux (cas improbable) et qu'une org existe, rattacher
UPDATE roles SET organization_id = (SELECT id FROM organizations ORDER BY created_at ASC LIMIT 1)
WHERE organization_id IS NULL
  AND EXISTS (SELECT 1 FROM organizations);

-- 7) contraintes finales (NOT NULL seulement si toutes les lignes sont renseignees)
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM roles WHERE organization_id IS NULL) THEN
        ALTER TABLE roles ALTER COLUMN organization_id SET NOT NULL;
    END IF;
END $$;

DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_roles_code') THEN
        ALTER TABLE roles DROP CONSTRAINT uq_roles_code;
    END IF;
END $$;

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uq_roles_organization_code') THEN
        IF NOT EXISTS (SELECT 1 FROM roles WHERE organization_id IS NULL) THEN
            ALTER TABLE roles ADD CONSTRAINT uq_roles_organization_code UNIQUE (organization_id, code);
        END IF;
    END IF;
END $$;

CREATE INDEX IF NOT EXISTS ix_roles_organization_id ON roles (organization_id);
