-- Script SQL V20__create_m3_indicator_tables.sql du module M3 Indicateurs.
CREATE TABLE indicators (
    id                 UUID         NOT NULL,
    project_id         UUID         NOT NULL,
    code               VARCHAR(50)  NOT NULL,
    title              VARCHAR(255) NOT NULL,
    definition         TEXT,
    level              VARCHAR(30),
    unit               VARCHAR(50),
    baseline           NUMERIC(19,4),
    frequency          VARCHAR(30),
    direction          VARCHAR(20)  NOT NULL DEFAULT 'INCREASE',
    calculation_method VARCHAR(50)  NOT NULL DEFAULT 'SUM_VALIDATED',
    source             VARCHAR(255),
    active             BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version            BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_indicators PRIMARY KEY (id),
    CONSTRAINT fk_indicators_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT uq_indicators_project_code UNIQUE (project_id, code),
    CONSTRAINT ck_indicators_code_not_blank CHECK (btrim(code) <> ''),
    CONSTRAINT ck_indicators_title_not_blank CHECK (btrim(title) <> ''),
    CONSTRAINT ck_indicators_direction CHECK (direction IN ('INCREASE','DECREASE')),
    CONSTRAINT ck_indicators_version_non_negative CHECK (version >= 0)
);

CREATE TABLE indicator_targets (
    id           UUID         NOT NULL,
    indicator_id UUID         NOT NULL,
    period_type  VARCHAR(20)  NOT NULL,
    period_start DATE         NOT NULL,
    period_end   DATE         NOT NULL,
    target_value NUMERIC(19,4) NOT NULL,
    active       BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_indicator_targets PRIMARY KEY (id),
    CONSTRAINT fk_indicator_targets_indicator FOREIGN KEY (indicator_id) REFERENCES indicators (id) ON DELETE CASCADE,
    CONSTRAINT ck_indicator_targets_period CHECK (period_end >= period_start),
    CONSTRAINT ck_indicator_targets_version_non_negative CHECK (version >= 0)
);

CREATE TABLE indicator_disaggregations (
    id           UUID         NOT NULL,
    indicator_id UUID         NOT NULL,
    dimension    VARCHAR(100) NOT NULL,
    values_json  TEXT,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_indicator_disaggregations PRIMARY KEY (id),
    CONSTRAINT fk_indicator_disaggregations_indicator FOREIGN KEY (indicator_id) REFERENCES indicators (id) ON DELETE CASCADE,
    CONSTRAINT ck_indicator_disaggregations_dimension_not_blank CHECK (btrim(dimension) <> '')
);

CREATE TABLE indicator_realisations (
    id           UUID         NOT NULL,
    indicator_id UUID         NOT NULL,
    period_start DATE,
    period_end   DATE,
    value        NUMERIC(19,4) NOT NULL,
    status       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    source       VARCHAR(255),
    manual       BOOLEAN      NOT NULL DEFAULT TRUE,
    zone_label   VARCHAR(255),
    submitted_by UUID,
    validated_by UUID,
    rejection_reason TEXT,
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version      BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_indicator_realisations PRIMARY KEY (id),
    CONSTRAINT fk_indicator_realisations_indicator FOREIGN KEY (indicator_id) REFERENCES indicators (id) ON DELETE CASCADE,
    CONSTRAINT fk_indicator_realisations_submitted_by FOREIGN KEY (submitted_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_indicator_realisations_validated_by FOREIGN KEY (validated_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_indicator_realisations_status CHECK (status IN ('DRAFT','SUBMITTED','VALIDATED','REJECTED')),
    CONSTRAINT ck_indicator_realisations_period CHECK (period_end IS NULL OR period_start IS NULL OR period_end >= period_start),
    CONSTRAINT ck_indicator_realisations_version_non_negative CHECK (version >= 0)
);

CREATE INDEX idx_indicators_project ON indicators (project_id);
CREATE INDEX idx_indicator_targets_indicator ON indicator_targets (indicator_id);
CREATE INDEX idx_indicator_disaggregations_indicator ON indicator_disaggregations (indicator_id);
CREATE INDEX idx_indicator_realisations_indicator ON indicator_realisations (indicator_id);
