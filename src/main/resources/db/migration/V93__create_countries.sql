-- Pays : niveau racine du référentiel géographique, au-dessus des régions.
CREATE TABLE countries (
    id       UUID         NOT NULL,
    code     VARCHAR(50)  NOT NULL,
    name     VARCHAR(200) NOT NULL,
    active   BOOLEAN      NOT NULL DEFAULT TRUE,
    version  BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_countries PRIMARY KEY (id),
    CONSTRAINT uq_countries_code UNIQUE (code),
    CONSTRAINT ck_countries_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_countries_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_countries_version_non_negative CHECK (version >= 0)
);

-- Nullable : les régions créées hors API (imports, jeux de test) restent valides.
ALTER TABLE regions ADD COLUMN country_id UUID;
ALTER TABLE regions
    ADD CONSTRAINT fk_regions_country FOREIGN KEY (country_id) REFERENCES countries (id) ON DELETE RESTRICT;
CREATE INDEX idx_regions_country ON regions (country_id);

-- Les régions existantes sont burkinabè (codes BF-xx) : on les rattache au Burkina Faso.
INSERT INTO countries (id, code, name) VALUES (gen_random_uuid(), 'BF', 'Burkina Faso');
UPDATE regions SET country_id = (SELECT id FROM countries WHERE code = 'BF');

COMMENT ON TABLE countries IS 'Pays, niveau racine du referentiel geographique';
