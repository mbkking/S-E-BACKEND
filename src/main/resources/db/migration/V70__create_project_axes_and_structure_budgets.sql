-- V70 : axes strategiques et budgets de structure (topo frontend, lot 3 : B23, B24).
--
-- 1. B23 : un axe strategique facultatif peut coiffer les composantes d'un projet.
-- 2. B24 : composantes et sous-composantes portent un budget prevu (montant positif),
--    controle applicatif bloquant (422 BUDGET_OVERFLOW) contre le budget du projet
--    et le budget du parent.
--
-- Migration additive : aucune donnee existante n'est supprimee ; les budgets
-- existants sont initialises a 0.

CREATE TABLE project_axes (
    id          UUID         NOT NULL,
    project_id  UUID         NOT NULL,
    code        VARCHAR(50),
    name        VARCHAR(200) NOT NULL,
    description TEXT,
    sort_order  INTEGER      NOT NULL DEFAULT 0,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version     BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_project_axes PRIMARY KEY (id),
    CONSTRAINT fk_project_axes_project FOREIGN KEY (project_id) REFERENCES projects (id) ON DELETE CASCADE,
    CONSTRAINT ck_project_axes_name_not_blank CHECK (btrim(name) <> ''),
    CONSTRAINT ck_project_axes_version_non_negative CHECK (version >= 0)
);

CREATE INDEX idx_project_axes_project ON project_axes (project_id, sort_order);

ALTER TABLE project_components
    ADD COLUMN axis_id UUID,
    ADD COLUMN budget NUMERIC(19, 2) NOT NULL DEFAULT 0;

ALTER TABLE project_components
    ADD CONSTRAINT fk_project_components_axis FOREIGN KEY (axis_id) REFERENCES project_axes (id) ON DELETE SET NULL,
    ADD CONSTRAINT ck_project_components_budget_non_negative CHECK (budget >= 0);

CREATE INDEX idx_project_components_axis ON project_components (axis_id);

ALTER TABLE project_subcomponents
    ADD COLUMN budget NUMERIC(19, 2) NOT NULL DEFAULT 0;

ALTER TABLE project_subcomponents
    ADD CONSTRAINT ck_project_subcomponents_budget_non_negative CHECK (budget >= 0);
