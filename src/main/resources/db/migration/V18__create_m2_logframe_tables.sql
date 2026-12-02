-- Script SQL V18__create_m2_logframe_tables.sql du module M2 Cadre logique.
CREATE TABLE logframes (
    id              UUID         NOT NULL,
    project_id      UUID         NOT NULL,
    version_number  INTEGER      NOT NULL DEFAULT 1,
    status          VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    title           VARCHAR(255),
    description     TEXT,
    created_by      UUID,
    published_at    TIMESTAMPTZ,
    published_by    UUID,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_logframes PRIMARY KEY (id),
    CONSTRAINT fk_logframes_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_logframes_created_by FOREIGN KEY (created_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT fk_logframes_published_by FOREIGN KEY (published_by) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_logframes_status CHECK (status IN ('DRAFT','PUBLISHED')),
    CONSTRAINT ck_logframes_version_positive CHECK (version_number > 0),
    CONSTRAINT uq_logframes_project_version UNIQUE (project_id, version_number)
);

CREATE TABLE logframe_results (
    id               UUID         NOT NULL,
    logframe_id      UUID         NOT NULL,
    parent_result_id UUID,
    level            VARCHAR(20)  NOT NULL,
    code             VARCHAR(50),
    title            VARCHAR(500) NOT NULL,
    description      TEXT,
    sort_order       INTEGER      NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_logframe_results PRIMARY KEY (id),
    CONSTRAINT fk_logframe_results_logframe FOREIGN KEY (logframe_id) REFERENCES logframes (id) ON DELETE CASCADE,
    CONSTRAINT fk_logframe_results_parent FOREIGN KEY (parent_result_id) REFERENCES logframe_results (id) ON DELETE SET NULL,
    CONSTRAINT ck_logframe_results_level CHECK (level IN ('IMPACT','EFFET','PRODUIT')),
    CONSTRAINT ck_logframe_results_title_not_blank CHECK (btrim(title) <> '')
);

CREATE TABLE logframe_result_activities (
    result_id   UUID NOT NULL,
    activity_id UUID NOT NULL,
    CONSTRAINT pk_logframe_result_activities PRIMARY KEY (result_id, activity_id),
    CONSTRAINT fk_lra_result FOREIGN KEY (result_id) REFERENCES logframe_results (id) ON DELETE CASCADE,
    CONSTRAINT fk_lra_activity FOREIGN KEY (activity_id) REFERENCES project_activities (id) ON DELETE CASCADE
);

CREATE TABLE logframe_result_indicators (
    result_id    UUID NOT NULL,
    indicator_id UUID NOT NULL,
    CONSTRAINT pk_logframe_result_indicators PRIMARY KEY (result_id, indicator_id),
    CONSTRAINT fk_lri_result FOREIGN KEY (result_id) REFERENCES logframe_results (id) ON DELETE CASCADE
);

CREATE TABLE logframe_assumptions (
    id              UUID         NOT NULL,
    result_id       UUID         NOT NULL,
    description     TEXT         NOT NULL,
    likelihood      VARCHAR(20),
    impact_level    VARCHAR(20),
    monitoring_plan TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_logframe_assumptions PRIMARY KEY (id),
    CONSTRAINT fk_logframe_assumptions_result FOREIGN KEY (result_id) REFERENCES logframe_results (id) ON DELETE CASCADE,
    CONSTRAINT ck_logframe_assumptions_desc_not_blank CHECK (btrim(description) <> '')
);

CREATE TABLE logframe_result_risks (
    result_id UUID NOT NULL,
    risk_id   UUID NOT NULL,
    CONSTRAINT pk_logframe_result_risks PRIMARY KEY (result_id, risk_id),
    CONSTRAINT fk_lrr_result FOREIGN KEY (result_id) REFERENCES logframe_results (id) ON DELETE CASCADE
);

CREATE INDEX idx_logframes_project ON logframes (project_id);
CREATE INDEX idx_logframe_results_logframe ON logframe_results (logframe_id);
CREATE INDEX idx_logframe_results_parent ON logframe_results (parent_result_id);
CREATE INDEX idx_logframe_assumptions_result ON logframe_assumptions (result_id);
