-- V85 : module M11, lot 5 « cloture » (specification 11).
--
-- Immobilisations et dotations aux amortissements (lineaire, prorata temporis), cloture
-- annuelle (resultat et a-nouveaux), etats SYCEBNL simplifies et export des ecritures.
-- Montages comptables a valider par l'expert-comptable.

INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), 'asset:manage', 'Gerer les immobilisations et leurs amortissements', 'asset', 'manage', NOW()
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE code = 'asset:manage');

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code = 'asset:manage'
WHERE r.code IN ('COMPTA', 'FIN')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

CREATE TABLE fin_assets (
    id                     UUID           NOT NULL,
    organization_id        UUID           NOT NULL REFERENCES organizations (id),
    project_id             UUID           REFERENCES projects (id),
    label                  VARCHAR(200)   NOT NULL,
    account_id             UUID           NOT NULL REFERENCES fin_accounts (id),
    depreciation_account_id UUID          NOT NULL REFERENCES fin_accounts (id),
    expense_account_id     UUID           NOT NULL REFERENCES fin_accounts (id),
    acquisition_date       DATE           NOT NULL,
    acquisition_value      NUMERIC(19, 2) NOT NULL,
    currency               VARCHAR(3)     NOT NULL,
    useful_life_months     INTEGER        NOT NULL,
    active                 BOOLEAN        NOT NULL DEFAULT TRUE,
    created_by             UUID           REFERENCES users (id),
    created_at             TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_assets PRIMARY KEY (id),
    CONSTRAINT ck_fin_assets_value CHECK (acquisition_value > 0),
    CONSTRAINT ck_fin_assets_life CHECK (useful_life_months BETWEEN 1 AND 600)
);

CREATE TABLE fin_asset_depreciations (
    asset_id    UUID           NOT NULL REFERENCES fin_assets (id),
    year        SMALLINT       NOT NULL,
    amount      NUMERIC(19, 2) NOT NULL,
    entry_id    UUID           REFERENCES fin_journal_entries (id),
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_asset_depreciations PRIMARY KEY (asset_id, year)
);

CREATE TABLE fin_fiscal_years (
    organization_id  UUID          NOT NULL REFERENCES organizations (id),
    year             SMALLINT      NOT NULL,
    status           VARCHAR(10)   NOT NULL DEFAULT 'CLOSED',
    closed_by        UUID          REFERENCES users (id),
    closed_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    result_json      TEXT          NOT NULL DEFAULT '{}',
    CONSTRAINT pk_fin_fiscal_years PRIMARY KEY (organization_id, year),
    CONSTRAINT ck_fin_fiscal_years_status CHECK (status IN ('CLOSED'))
);
