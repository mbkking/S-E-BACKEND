-- V5 : roles, permissions et liaison role-permission.
-- Le catalogue de permissions est alimente par migration (lecture seule, B-07).
-- Les roles systeme sont proteges ; aucune suppression physique n'est prevue.

CREATE TABLE roles (
    id          UUID         NOT NULL,
    code        VARCHAR(40)  NOT NULL,
    name        VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    system      BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_roles PRIMARY KEY (id),
    CONSTRAINT uq_roles_code UNIQUE (code),
    CONSTRAINT ck_roles_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_roles_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_roles_version_non_negative CHECK (version >= 0)
);

CREATE TABLE permissions (
    id          UUID         NOT NULL,
    code        VARCHAR(100) NOT NULL,
    resource    VARCHAR(50)  NOT NULL,
    action      VARCHAR(50)  NOT NULL,
    description VARCHAR(500),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_permissions PRIMARY KEY (id),
    CONSTRAINT uq_permissions_code UNIQUE (code),
    CONSTRAINT uq_permissions_resource_action UNIQUE (resource, action),
    CONSTRAINT ck_permissions_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_permissions_resource_not_blank CHECK (btrim(resource) <> ''),
    CONSTRAINT ck_permissions_action_not_blank CHECK (btrim(action) <> '')
);

CREATE TABLE role_permissions (
    role_id       UUID NOT NULL,
    permission_id UUID NOT NULL,
    CONSTRAINT pk_role_permissions PRIMARY KEY (role_id, permission_id),
    CONSTRAINT fk_role_permissions_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_role_permissions_permission FOREIGN KEY (permission_id) REFERENCES permissions (id) ON DELETE RESTRICT
);

COMMENT ON TABLE roles IS 'Roles ; les roles systeme sont proteges et non supprimables';
COMMENT ON TABLE permissions IS 'Catalogue de permissions en lecture seule, alimente par migrations';
COMMENT ON COLUMN roles.system IS 'Role systeme protege contre modification/suppression non controlee';
