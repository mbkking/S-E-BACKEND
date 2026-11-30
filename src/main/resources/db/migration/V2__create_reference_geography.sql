-- V2 : referentiels geographiques normalises (decision B-02).
-- Une affectation de role porte au plus un niveau geographique (voir V6).

CREATE TABLE regions (
    id         UUID         NOT NULL,
    code       VARCHAR(50)  NOT NULL,
    name       VARCHAR(200) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    version    BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_regions PRIMARY KEY (id),
    CONSTRAINT uq_regions_code UNIQUE (code),
    CONSTRAINT ck_regions_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_regions_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_regions_version_non_negative CHECK (version >= 0)
);

CREATE TABLE departments (
    id         UUID         NOT NULL,
    region_id  UUID         NOT NULL,
    code       VARCHAR(50)  NOT NULL,
    name       VARCHAR(200) NOT NULL,
    active     BOOLEAN      NOT NULL DEFAULT TRUE,
    version    BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_departments PRIMARY KEY (id),
    CONSTRAINT uq_departments_region_code UNIQUE (region_id, code),
    CONSTRAINT fk_departments_region FOREIGN KEY (region_id) REFERENCES regions (id) ON DELETE RESTRICT,
    CONSTRAINT ck_departments_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_departments_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_departments_version_non_negative CHECK (version >= 0)
);

CREATE TABLE communes (
    id             UUID         NOT NULL,
    department_id  UUID         NOT NULL,
    code           VARCHAR(50)  NOT NULL,
    name           VARCHAR(200) NOT NULL,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    version        BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_communes PRIMARY KEY (id),
    CONSTRAINT uq_communes_department_code UNIQUE (department_id, code),
    CONSTRAINT fk_communes_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT ck_communes_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_communes_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_communes_version_non_negative CHECK (version >= 0)
);

CREATE TABLE villages (
    id          UUID         NOT NULL,
    commune_id  UUID         NOT NULL,
    code        VARCHAR(50)  NOT NULL,
    name        VARCHAR(200) NOT NULL,
    active      BOOLEAN      NOT NULL DEFAULT TRUE,
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_villages PRIMARY KEY (id),
    CONSTRAINT uq_villages_commune_code UNIQUE (commune_id, code),
    CONSTRAINT fk_villages_commune FOREIGN KEY (commune_id) REFERENCES communes (id) ON DELETE RESTRICT,
    CONSTRAINT ck_villages_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_villages_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_villages_version_non_negative CHECK (version >= 0)
);

COMMENT ON TABLE regions IS 'Niveau geographique racine (region)';
COMMENT ON TABLE departments IS 'Departement rattache a une region';
COMMENT ON TABLE communes IS 'Commune rattachee a un departement';
COMMENT ON TABLE villages IS 'Village rattache a une commune';
