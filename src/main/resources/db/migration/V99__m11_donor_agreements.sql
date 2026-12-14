-- V84 : module M11, lot 4 « bailleurs » (specification 3.7, 6.6).
--
-- Conventions de financement et tranches. La reception d'une tranche genere l'ecriture
-- D 52x banque / C 458 fonds du bailleur [a valider par l'expert-comptable]. La situation
-- des fonds rapproche le recu, les depenses justifiees et la tresorerie du projet.
-- Tables prefixees fin_ : distinctes de finance_conventions / finance_tranches (V72).

INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), p.code, p.description, p.resource, p.action, NOW()
FROM (VALUES
    ('budget:revise', 'Gerer les conventions de financement et reviser le budget', 'budget', 'revise'),
    ('donor_report:read', 'Lire la situation des fonds et le rapport financier bailleur', 'donor_report', 'read')
) AS p(code, description, resource, action)
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permissions.code = p.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES ('FIN', 'budget:revise'),
             ('COMPTA', 'donor_report:read'), ('FIN', 'donor_report:read'),
             ('COORD', 'donor_report:read'), ('DIR', 'donor_report:read')) AS m(role_code, permission_code)
JOIN roles r ON r.code = m.role_code
JOIN permissions p ON p.code = m.permission_code
WHERE NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

CREATE TABLE fin_donor_agreements (
    id                 UUID           NOT NULL,
    organization_id    UUID           NOT NULL REFERENCES organizations (id),
    project_id         UUID           NOT NULL REFERENCES projects (id),
    donor_id           UUID           NOT NULL REFERENCES donors (id),
    reference          VARCHAR(80)    NOT NULL,
    amount             NUMERIC(19, 2) NOT NULL,
    currency           VARCHAR(3)     NOT NULL,
    start_date         DATE           NOT NULL,
    end_date           DATE           NOT NULL,
    eligibility_rules  TEXT,
    created_by         UUID           REFERENCES users (id),
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT now(),
    version            BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_donor_agreements PRIMARY KEY (id),
    CONSTRAINT uq_fin_donor_agreements_reference UNIQUE (organization_id, reference),
    CONSTRAINT ck_fin_donor_agreements_amount CHECK (amount > 0),
    CONSTRAINT ck_fin_donor_agreements_dates CHECK (end_date >= start_date)
);

CREATE TABLE fin_donor_tranches (
    id                   UUID           NOT NULL,
    agreement_id         UUID           NOT NULL REFERENCES fin_donor_agreements (id) ON DELETE CASCADE,
    label                VARCHAR(120)   NOT NULL,
    expected_amount      NUMERIC(19, 2) NOT NULL,
    expected_date        DATE           NOT NULL,
    received_amount      NUMERIC(19, 2),
    received_at          DATE,
    treasury_account_id  UUID           REFERENCES fin_treasury_accounts (id),
    journal_entry_id     UUID           REFERENCES fin_journal_entries (id),
    received_by          UUID           REFERENCES users (id),
    sort_order           SMALLINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_donor_tranches PRIMARY KEY (id),
    CONSTRAINT ck_fin_donor_tranches_amount CHECK (expected_amount > 0 AND (received_amount IS NULL OR received_amount > 0))
);
