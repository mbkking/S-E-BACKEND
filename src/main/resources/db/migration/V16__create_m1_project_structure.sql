-- Script SQL V16__create_m1_project_structure.sql du module M1 Projets et programmes.
CREATE TABLE project_objectives (
    id          UUID        NOT NULL,
    project_id  UUID        NOT NULL,
    type        VARCHAR(20) NOT NULL,
    text        TEXT        NOT NULL,
    sort_order  INTEGER     NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    version     BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_objectives PRIMARY KEY (id),
    CONSTRAINT fk_project_objectives_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT ck_project_objectives_type CHECK (type IN ('GENERAL','SPECIFIC')),
    CONSTRAINT ck_project_objectives_text_not_blank CHECK (btrim(text) <> ''),
    CONSTRAINT ck_project_objectives_version_non_negative CHECK (version >= 0)
);

CREATE TABLE project_zones (
    id            UUID        NOT NULL,
    project_id    UUID        NOT NULL,
    region_id     UUID,
    department_id UUID,
    commune_id    UUID,
    village_id    UUID,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CONSTRAINT pk_project_zones PRIMARY KEY (id),
    CONSTRAINT fk_project_zones_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_zones_region FOREIGN KEY (region_id) REFERENCES regions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_zones_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_zones_commune FOREIGN KEY (commune_id) REFERENCES communes (id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_zones_village FOREIGN KEY (village_id) REFERENCES villages (id) ON DELETE RESTRICT,
    CONSTRAINT ck_project_zones_one_level CHECK (
        (CASE WHEN region_id IS NULL THEN 0 ELSE 1 END
       + CASE WHEN department_id IS NULL THEN 0 ELSE 1 END
       + CASE WHEN commune_id IS NULL THEN 0 ELSE 1 END
       + CASE WHEN village_id IS NULL THEN 0 ELSE 1 END) = 1
    )
);

CREATE TABLE project_team_assignments (
    id          UUID        NOT NULL,
    project_id  UUID        NOT NULL,
    user_id     UUID        NOT NULL,
    role_label  VARCHAR(100),
    zone_id     UUID,
    start_date  DATE,
    end_date    DATE,
    active      BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT now(),
    version     BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_team_assignments PRIMARY KEY (id),
    CONSTRAINT fk_project_team_assignments_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_team_assignments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_team_assignments_zone FOREIGN KEY (zone_id) REFERENCES project_zones (id) ON DELETE SET NULL,
    CONSTRAINT ck_project_team_assignments_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_project_team_assignments_version_non_negative CHECK (version >= 0)
);

CREATE TABLE project_components (
    id          UUID         NOT NULL,
    project_id  UUID         NOT NULL,
    code        VARCHAR(50),
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_components PRIMARY KEY (id),
    CONSTRAINT fk_project_components_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT ck_project_components_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_project_components_version_non_negative CHECK (version >= 0)
);

CREATE TABLE project_subcomponents (
    id            UUID         NOT NULL,
    component_id  UUID         NOT NULL,
    code          VARCHAR(50),
    name          VARCHAR(200) NOT NULL,
    description   TEXT,
    sort_order    INTEGER      NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version       BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_subcomponents PRIMARY KEY (id),
    CONSTRAINT fk_project_subcomponents_component FOREIGN KEY (component_id) REFERENCES project_components (id) ON DELETE CASCADE,
    CONSTRAINT ck_project_subcomponents_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_project_subcomponents_version_non_negative CHECK (version >= 0)
);

CREATE TABLE project_activities (
    id               UUID         NOT NULL,
    project_id       UUID         NOT NULL,
    subcomponent_id  UUID         NOT NULL,
    code             VARCHAR(50),
    name             VARCHAR(200) NOT NULL,
    description      TEXT,
    status           VARCHAR(30)  NOT NULL DEFAULT 'PLANNED',
    start_date       DATE,
    end_date         DATE,
    quantity         NUMERIC(19,2),
    unit             VARCHAR(50),
    responsible_user_id UUID,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version          BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_activities PRIMARY KEY (id),
    CONSTRAINT fk_project_activities_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_activities_subcomponent FOREIGN KEY (subcomponent_id) REFERENCES project_subcomponents (id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_activities_responsible FOREIGN KEY (responsible_user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT ck_project_activities_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_project_activities_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_project_activities_quantity_non_negative CHECK (quantity IS NULL OR quantity >= 0),
    CONSTRAINT ck_project_activities_version_non_negative CHECK (version >= 0)
);

CREATE TABLE project_activity_assignments (
    id           UUID        NOT NULL,
    activity_id  UUID        NOT NULL,
    user_id      UUID        NOT NULL,
    role_label   VARCHAR(100),
    zone_id      UUID,
    start_date   DATE,
    end_date     DATE,
    active       BOOLEAN     NOT NULL DEFAULT TRUE,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    version      BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_activity_assignments PRIMARY KEY (id),
    CONSTRAINT fk_project_activity_assignments_activity FOREIGN KEY (activity_id) REFERENCES project_activities (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_activity_assignments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_project_activity_assignments_zone FOREIGN KEY (zone_id) REFERENCES project_zones (id) ON DELETE SET NULL,
    CONSTRAINT ck_project_activity_assignments_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_project_activity_assignments_version_non_negative CHECK (version >= 0)
);

CREATE TABLE project_calendar_items (
    id          UUID         NOT NULL,
    project_id  UUID         NOT NULL,
    label       VARCHAR(200) NOT NULL,
    description TEXT,
    start_date  DATE,
    end_date    DATE,
    milestone   BOOLEAN      NOT NULL DEFAULT FALSE,
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_calendar_items PRIMARY KEY (id),
    CONSTRAINT fk_project_calendar_items_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT ck_project_calendar_items_label_not_blank CHECK (btrim(label) <> ''),
    CONSTRAINT ck_project_calendar_items_dates CHECK (end_date IS NULL OR start_date IS NULL OR end_date >= start_date),
    CONSTRAINT ck_project_calendar_items_version_non_negative CHECK (version >= 0)
);

CREATE TABLE project_history (
    id          UUID         NOT NULL,
    project_id  UUID         NOT NULL,
    action      VARCHAR(100) NOT NULL,
    status_from VARCHAR(30),
    status_to   VARCHAR(30),
    actor_id    UUID,
    comment     TEXT,
    payload     JSONB,
    occurred_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_project_history PRIMARY KEY (id),
    CONSTRAINT fk_project_history_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT fk_project_history_actor FOREIGN KEY (actor_id) REFERENCES users (id) ON DELETE SET NULL,
    CONSTRAINT ck_project_history_action_not_blank CHECK (btrim(action) <> '')
);

CREATE INDEX idx_project_objectives_project ON project_objectives (project_id);
CREATE INDEX idx_project_zones_project ON project_zones (project_id);
CREATE INDEX idx_project_team_project ON project_team_assignments (project_id);
CREATE INDEX idx_project_team_user ON project_team_assignments (user_id);
CREATE INDEX idx_project_components_project ON project_components (project_id);
CREATE INDEX idx_project_subcomponents_component ON project_subcomponents (component_id);
CREATE INDEX idx_project_activities_project ON project_activities (project_id);
CREATE INDEX idx_project_activities_subcomponent ON project_activities (subcomponent_id);
CREATE INDEX idx_project_activity_assignments_activity ON project_activity_assignments (activity_id);
CREATE INDEX idx_project_calendar_project ON project_calendar_items (project_id);
CREATE INDEX idx_project_history_project_occurred ON project_history (project_id, occurred_at DESC);
