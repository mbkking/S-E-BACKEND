-- V6 : affectations de roles contextualisees (B-01, B-02, B-03).
-- Une affectation porte une organisation obligatoire, un projet optionnel et
-- au plus un niveau geographique.

CREATE TABLE user_role_assignments (
    id               UUID        NOT NULL,
    user_id          UUID        NOT NULL,
    role_id          UUID        NOT NULL,
    organization_id  UUID        NOT NULL,
    project_id       UUID,
    region_id        UUID,
    department_id    UUID,
    commune_id       UUID,
    village_id       UUID,
    assigned_by      UUID,
    assigned_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    version          BIGINT      NOT NULL DEFAULT 0,
    CONSTRAINT pk_user_role_assignments PRIMARY KEY (id),
    CONSTRAINT fk_user_role_assignments_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_role_assignments_role FOREIGN KEY (role_id) REFERENCES roles (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_role_assignments_organization FOREIGN KEY (organization_id) REFERENCES organizations (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_role_assignments_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_role_assignments_region FOREIGN KEY (region_id) REFERENCES regions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_role_assignments_department FOREIGN KEY (department_id) REFERENCES departments (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_role_assignments_commune FOREIGN KEY (commune_id) REFERENCES communes (id) ON DELETE RESTRICT,
    CONSTRAINT fk_user_role_assignments_village FOREIGN KEY (village_id) REFERENCES villages (id) ON DELETE RESTRICT,
    CONSTRAINT uq_user_role_assignments_scope UNIQUE NULLS NOT DISTINCT (
        user_id, role_id, organization_id, project_id,
        region_id, department_id, commune_id, village_id
    ),
    CONSTRAINT ck_user_role_assignments_single_zone CHECK (
        num_nonnulls(region_id, department_id, commune_id, village_id) <= 1
    ),
    CONSTRAINT ck_user_role_assignments_version_non_negative CHECK (version >= 0)
);

COMMENT ON TABLE user_role_assignments IS 'Affectations de roles par organisation, projet et au plus une zone';
COMMENT ON COLUMN user_role_assignments.assigned_by IS 'Reference logique a l acteur, sans FK bloquante';
