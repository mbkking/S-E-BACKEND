-- V83 : module M11, lot 3 « tresorerie » (specification 3.3, 6.4).
--
-- Comptes bancaires et caisses (chacun avec son sous-compte 521x / 571x et son journal),
-- virements internes (compte 585), arretes de caisse et rapprochements bancaires.
-- Chaque operation est preparee par une personne et validee par une autre.

INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), p.code, p.description, p.resource, p.action, NOW()
FROM (VALUES
    ('cash:manage', 'Mouvements de tresorerie : virements internes, comptage de caisse', 'cash', 'manage'),
    ('cash:close', 'Valider un virement interne ou un arrete de caisse', 'cash', 'close'),
    ('bank:reconcile', 'Preparer et valider un rapprochement bancaire', 'bank', 'reconcile')
) AS p(code, description, resource, action)
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permissions.code = p.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES ('COMPTA', 'cash:manage'), ('FIN', 'cash:close'), ('COMPTA', 'bank:reconcile'), ('FIN', 'bank:reconcile')) AS m(role_code, permission_code)
JOIN roles r ON r.code = m.role_code
JOIN permissions p ON p.code = m.permission_code
WHERE NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

CREATE TABLE fin_treasury_accounts (
    id               UUID          NOT NULL,
    organization_id  UUID          NOT NULL REFERENCES organizations (id),
    type             VARCHAR(10)   NOT NULL,
    label            VARCHAR(160)  NOT NULL,
    account_id       UUID          NOT NULL REFERENCES fin_accounts (id),
    journal_id       UUID          NOT NULL REFERENCES fin_journals (id),
    project_id       UUID          REFERENCES projects (id),
    currency         VARCHAR(3)    NOT NULL,
    bank_name        VARCHAR(120),
    iban_masked      VARCHAR(40),
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_treasury_accounts PRIMARY KEY (id),
    CONSTRAINT uq_fin_treasury_accounts_account UNIQUE (account_id),
    CONSTRAINT uq_fin_treasury_accounts_journal UNIQUE (journal_id),
    CONSTRAINT ck_fin_treasury_accounts_type CHECK (type IN ('BANK', 'CASH'))
);

ALTER TABLE fin_journals
    ADD CONSTRAINT fk_fin_journals_treasury FOREIGN KEY (treasury_account_id) REFERENCES fin_treasury_accounts (id);

ALTER TABLE fin_payments ADD COLUMN treasury_account_id UUID REFERENCES fin_treasury_accounts (id);

CREATE TABLE fin_cash_transfers (
    id               UUID           NOT NULL,
    organization_id  UUID           NOT NULL REFERENCES organizations (id),
    from_account_id  UUID           NOT NULL REFERENCES fin_treasury_accounts (id),
    to_account_id    UUID           NOT NULL REFERENCES fin_treasury_accounts (id),
    amount           NUMERIC(19, 2) NOT NULL,
    transfer_date    DATE           NOT NULL,
    label            VARCHAR(255),
    status           VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    requested_by     UUID           REFERENCES users (id),
    decided_by       UUID           REFERENCES users (id),
    decided_at       TIMESTAMPTZ,
    decision_comment TEXT,
    out_entry_id     UUID           REFERENCES fin_journal_entries (id),
    in_entry_id      UUID           REFERENCES fin_journal_entries (id),
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_cash_transfers PRIMARY KEY (id),
    CONSTRAINT ck_fin_cash_transfers_amount CHECK (amount > 0),
    CONSTRAINT ck_fin_cash_transfers_accounts CHECK (from_account_id <> to_account_id),
    CONSTRAINT ck_fin_cash_transfers_status CHECK (status IN ('PENDING', 'VALIDATED', 'REJECTED'))
);

CREATE TABLE fin_cash_counts (
    id                   UUID           NOT NULL,
    treasury_account_id  UUID           NOT NULL REFERENCES fin_treasury_accounts (id),
    counted_at           DATE           NOT NULL,
    theoretical_balance  NUMERIC(19, 2) NOT NULL,
    counted_balance      NUMERIC(19, 2) NOT NULL,
    difference           NUMERIC(19, 2) NOT NULL,
    comment              TEXT,
    status               VARCHAR(20)    NOT NULL DEFAULT 'DRAFT',
    counted_by           UUID           REFERENCES users (id),
    closed_by            UUID           REFERENCES users (id),
    closed_at            TIMESTAMPTZ,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_cash_counts PRIMARY KEY (id),
    CONSTRAINT ck_fin_cash_counts_status CHECK (status IN ('DRAFT', 'VALIDATED'))
);

CREATE TABLE fin_bank_reconciliations (
    id                   UUID           NOT NULL,
    treasury_account_id  UUID           NOT NULL REFERENCES fin_treasury_accounts (id),
    statement_date       DATE           NOT NULL,
    statement_balance    NUMERIC(19, 2) NOT NULL,
    book_balance         NUMERIC(19, 2) NOT NULL,
    unmatched_balance    NUMERIC(19, 2) NOT NULL,
    gap                  NUMERIC(19, 2) NOT NULL,
    status               VARCHAR(20)    NOT NULL DEFAULT 'DRAFT',
    prepared_by          UUID           REFERENCES users (id),
    validated_by         UUID           REFERENCES users (id),
    validated_at         TIMESTAMPTZ,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_bank_reconciliations PRIMARY KEY (id),
    CONSTRAINT ck_fin_bank_reconciliations_status CHECK (status IN ('DRAFT', 'VALIDATED'))
);

CREATE TABLE fin_bank_reconciliation_items (
    reconciliation_id  UUID  NOT NULL REFERENCES fin_bank_reconciliations (id) ON DELETE CASCADE,
    journal_line_id    UUID  NOT NULL REFERENCES fin_journal_lines (id),
    CONSTRAINT pk_fin_bank_reconciliation_items PRIMARY KEY (reconciliation_id, journal_line_id)
);

CREATE INDEX idx_fin_reconciliation_items_line ON fin_bank_reconciliation_items (journal_line_id);
