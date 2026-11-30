-- V4 : comptes utilisateurs.
-- Aucun compte reel n'est insere ici ; le bootstrap admin est une commande
-- documentee et idempotente (variables d'environnement, mot de passe temporaire).

CREATE TABLE users (
    id                    UUID          NOT NULL,
    organization_id       UUID          NOT NULL,
    email                 VARCHAR(320)  NOT NULL,
    first_name            VARCHAR(100)  NOT NULL,
    last_name             VARCHAR(100)  NOT NULL,
    phone                 VARCHAR(30),
    password_hash         VARCHAR(255)  NOT NULL,
    active                BOOLEAN       NOT NULL DEFAULT TRUE,
    locked_until          TIMESTAMPTZ,
    failed_login_attempts INTEGER       NOT NULL DEFAULT 0,
    must_change_password  BOOLEAN       NOT NULL DEFAULT TRUE,
    password_changed_at   TIMESTAMPTZ,
    last_login_at         TIMESTAMPTZ,
    authz_version         BIGINT        NOT NULL DEFAULT 0,
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    created_by            UUID,
    version               BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_users PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT fk_users_organization FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE RESTRICT,
    CONSTRAINT ck_users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT ck_users_email_not_blank CHECK (btrim(email) <> ''),
    CONSTRAINT ck_users_first_name_not_blank CHECK (btrim(first_name) <> ''),
    CONSTRAINT ck_users_last_name_not_blank CHECK (btrim(last_name) <> ''),
    CONSTRAINT ck_users_failed_attempts_non_negative CHECK (failed_login_attempts >= 0),
    CONSTRAINT ck_users_authz_version_non_negative CHECK (authz_version >= 0),
    CONSTRAINT ck_users_version_non_negative CHECK (version >= 0)
);

COMMENT ON TABLE users IS 'Comptes utilisateurs ; aucune suppression physique, desactivation uniquement';
COMMENT ON COLUMN users.email IS 'Email normalise en minuscules, unique';
COMMENT ON COLUMN users.password_hash IS 'Hash Argon2id, jamais journalise ni expose';
COMMENT ON COLUMN users.authz_version IS 'Version d autorisation incrementee a chaque changement de role ou de perimetre';
COMMENT ON COLUMN users.must_change_password IS 'Mot de passe temporaire a changer a la premiere connexion';
