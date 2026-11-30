-- V3 : ancre de perimetre projet (decision B-03).
-- Table volontairement minimale ; M1 l'enrichira sans refonte du socle.

CREATE TABLE projects (
    id               UUID         NOT NULL,
    organization_id  UUID         NOT NULL,
    code             VARCHAR(50)  NOT NULL,
    name             VARCHAR(200) NOT NULL,
    active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_projects PRIMARY KEY (id),
    CONSTRAINT uq_projects_organization_code UNIQUE (organization_id, code),
    CONSTRAINT fk_projects_organization FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE RESTRICT,
    CONSTRAINT ck_projects_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_projects_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_projects_version_non_negative CHECK (version >= 0)
);

COMMENT ON TABLE projects IS 'Ancre de perimetre projet du socle ; aucune API metier en Module 0';
