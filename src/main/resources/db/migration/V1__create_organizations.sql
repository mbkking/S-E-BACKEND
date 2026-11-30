-- V1 : socle des organisations.
-- Aucune donnee reelle n'est inseree ici ; l'organisation par defaut et le
-- premier compte administrateur sont crees par une commande de bootstrap.

CREATE TABLE organizations (
    id          UUID         NOT NULL,
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(200) NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_organizations PRIMARY KEY (id),
    CONSTRAINT uq_organizations_code UNIQUE (code),
    CONSTRAINT ck_organizations_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_organizations_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_organizations_version_non_negative CHECK (version >= 0)
);

CREATE INDEX ix_organizations_active ON organizations (active);

COMMENT ON TABLE organizations IS 'Organisation porteuse des utilisateurs, projets et perimetres';
COMMENT ON COLUMN organizations.code IS 'Code stable et unique, en majuscules par convention applicative';
COMMENT ON COLUMN organizations.version IS 'Version de verrouillage optimiste';
