-- V80 : module M11, lot 2 « chaine de la depense ».
-- Specification : suivie_front/docs/cadrage/M11_SPEC_BACKEND.md (sections 2, 3.2, 3.4, 3.5,
-- 3.8, 4, 5) et M11_GESTION_FINANCIERE.md (sections 3 et 4).
--
-- Trois circuits : depense avec bon de commande, petite depense, avance au personnel.
-- Regle centrale (R1) : aucune depense n'est payee ou decaissee sans la validation du
-- coordinateur (ou du directeur quand le coordinateur est le demandeur, R2).

-- 1. Droits du lot 2 -----------------------------------------------------------------------------

INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), p.code, p.description, p.resource, p.action, NOW()
FROM (VALUES
    ('expense:request', 'Creer une demande de depense', 'expense', 'request'),
    ('expense:impute', 'Imputer une depense et controler ses pieces', 'expense', 'impute'),
    ('expense:check', 'Controle financier d''une depense', 'expense', 'check'),
    ('purchase_order:prepare', 'Preparer un bon de commande', 'purchase_order', 'prepare'),
    ('purchase_order:sign', 'Signer un bon de commande (engagement)', 'purchase_order', 'sign'),
    ('purchase_order:endorse', 'Viser un bon de commande (chef de projet)', 'purchase_order', 'endorse'),
    ('expense:validate', 'Valider une depense (decision finale)', 'expense', 'validate'),
    ('delivery:record', 'Constater le service fait', 'delivery', 'record'),
    ('invoice:record', 'Enregistrer une facture (liquidation)', 'invoice', 'record'),
    ('payment:order', 'Ordonner un paiement', 'payment', 'order'),
    ('payment:execute', 'Executer un paiement ou un decaissement', 'payment', 'execute'),
    ('expense:justify', 'Deposer les pieces d''une petite depense ou d''une avance', 'expense', 'justify'),
    ('advance:settle', 'Solder une avance', 'advance', 'settle')
) AS p(code, description, resource, action)
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permissions.code = p.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES
    ('AGENT', 'expense:request'), ('CP', 'expense:request'), ('COORD', 'expense:request'),
    ('COMPTA', 'expense:impute'),
    ('FIN', 'expense:check'),
    ('COMPTA', 'purchase_order:prepare'),
    ('FIN', 'purchase_order:sign'),
    ('CP', 'purchase_order:endorse'),
    ('COORD', 'expense:validate'), ('DIR', 'expense:validate'),
    ('AGENT', 'delivery:record'), ('CP', 'delivery:record'),
    ('COMPTA', 'invoice:record'),
    ('FIN', 'payment:order'),
    ('COMPTA', 'payment:execute'),
    ('AGENT', 'expense:justify'), ('CP', 'expense:justify'), ('COORD', 'expense:justify'),
    ('FIN', 'advance:settle')
) AS m(role_code, permission_code)
JOIN roles r ON r.code = m.role_code
JOIN permissions p ON p.code = m.permission_code
WHERE NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 2. Parametres par organisation (specification 3.8) ---------------------------------------------

CREATE TABLE fin_settings (
    organization_id                 UUID           NOT NULL REFERENCES organizations (id),
    petty_expense_ceiling           NUMERIC(19, 2) NOT NULL DEFAULT 100000,
    quotes_required_above           NUMERIC(19, 2) NOT NULL DEFAULT 3000000,
    quotes_required_count           SMALLINT       NOT NULL DEFAULT 3,
    invoice_gap_tolerance_percent   NUMERIC(5, 2)  NOT NULL DEFAULT 5,
    petty_justification_days        SMALLINT       NOT NULL DEFAULT 2,
    advance_justification_days      SMALLINT       NOT NULL DEFAULT 7,
    cp_endorsement_required         BOOLEAN        NOT NULL DEFAULT TRUE,
    updated_at                      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    version                         BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_settings PRIMARY KEY (organization_id)
);

-- 3. Compteurs (numeros DEP-2026-0001, BC-2026-0001) ---------------------------------------------

CREATE TABLE fin_sequences (
    organization_id  UUID         NOT NULL REFERENCES organizations (id),
    name             VARCHAR(20)  NOT NULL,
    year             SMALLINT     NOT NULL,
    next_value       INTEGER      NOT NULL,
    CONSTRAINT pk_fin_sequences PRIMARY KEY (organization_id, name, year)
);

-- 4. Fournisseurs et compte de charge par defaut d'une ligne budgetaire -------------------------

CREATE TABLE fin_suppliers (
    id               UUID          NOT NULL,
    organization_id  UUID          NOT NULL REFERENCES organizations (id),
    name             VARCHAR(200)  NOT NULL,
    tax_id           VARCHAR(50),
    phone            VARCHAR(30),
    address          VARCHAR(255),
    account_id       UUID          REFERENCES fin_accounts (id),
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_suppliers PRIMARY KEY (id)
);

CREATE INDEX idx_fin_suppliers_org_name ON fin_suppliers (organization_id, lower(name));

ALTER TABLE budget_lines ADD COLUMN account_id UUID REFERENCES fin_accounts (id);

-- 5. Depenses ------------------------------------------------------------------------------------

CREATE TABLE fin_expenses (
    id                    UUID           NOT NULL,
    organization_id       UUID           NOT NULL REFERENCES organizations (id),
    reference             VARCHAR(30)    NOT NULL,
    kind                  VARCHAR(20)    NOT NULL,
    project_id            UUID           NOT NULL REFERENCES projects (id),
    budget_line_id        UUID           NOT NULL REFERENCES budget_lines (id),
    object                VARCHAR(255)   NOT NULL,
    justification         TEXT,
    estimated_amount      NUMERIC(19, 2) NOT NULL,
    amount                NUMERIC(19, 2),
    currency              VARCHAR(3)     NOT NULL,
    status                VARCHAR(30)    NOT NULL DEFAULT 'DRAFT',
    requested_by          UUID           NOT NULL REFERENCES users (id),
    supplier_id           UUID           REFERENCES fin_suppliers (id),
    account_id            UUID           REFERENCES fin_accounts (id),
    component_id          UUID,
    subcomponent_id       UUID,
    activity_id           UUID,
    donor_id              UUID,
    zone_id               UUID,
    quote_document_ids    TEXT           NOT NULL DEFAULT '[]',
    split_warning         BOOLEAN        NOT NULL DEFAULT FALSE,
    due_justification_at  DATE,
    imputed_by            UUID           REFERENCES users (id),
    checked_by            UUID           REFERENCES users (id),
    validated_by          UUID           REFERENCES users (id),
    validated_at          TIMESTAMPTZ,
    payment_ordered_by    UUID           REFERENCES users (id),
    paid_by               UUID           REFERENCES users (id),
    created_at            TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_at            TIMESTAMPTZ    NOT NULL DEFAULT now(),
    version               BIGINT         NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_expenses PRIMARY KEY (id),
    CONSTRAINT uq_fin_expenses_reference UNIQUE (organization_id, reference),
    CONSTRAINT ck_fin_expenses_kind CHECK (kind IN ('PURCHASE_ORDER', 'PETTY', 'ADVANCE')),
    CONSTRAINT ck_fin_expenses_amounts CHECK (estimated_amount > 0 AND (amount IS NULL OR amount > 0)),
    CONSTRAINT ck_fin_expenses_status CHECK (status IN ('DRAFT', 'SUBMITTED', 'IMPUTED', 'CHECKED',
        'COMMITTED', 'ENDORSED', 'VALIDATED', 'DELIVERED', 'LIQUIDATED', 'PAYMENT_ORDERED', 'PAID',
        'DISBURSED', 'JUSTIFIED', 'CHECKED_JUSTIFICATION', 'CLOSED', 'SETTLED', 'CANCELLED'))
);

CREATE INDEX idx_fin_expenses_project_status ON fin_expenses (project_id, status);
CREATE INDEX idx_fin_expenses_line_status ON fin_expenses (budget_line_id, status);
CREATE INDEX idx_fin_expenses_requester ON fin_expenses (requested_by, kind, status);

CREATE TABLE fin_purchase_orders (
    id            UUID           NOT NULL,
    expense_id    UUID           NOT NULL REFERENCES fin_expenses (id),
    number        VARCHAR(30)    NOT NULL,
    supplier_id   UUID           NOT NULL REFERENCES fin_suppliers (id),
    amount        NUMERIC(19, 2) NOT NULL,
    currency      VARCHAR(3)     NOT NULL,
    lines_json    TEXT           NOT NULL DEFAULT '[]',
    prepared_by   UUID           REFERENCES users (id),
    prepared_at   TIMESTAMPTZ    NOT NULL DEFAULT now(),
    signed_by     UUID           REFERENCES users (id),
    signed_at     TIMESTAMPTZ,
    CONSTRAINT pk_fin_purchase_orders PRIMARY KEY (id),
    CONSTRAINT uq_fin_purchase_orders_expense UNIQUE (expense_id),
    CONSTRAINT ck_fin_purchase_orders_amount CHECK (amount > 0)
);

CREATE TABLE fin_deliveries (
    id            UUID          NOT NULL,
    expense_id    UUID          NOT NULL REFERENCES fin_expenses (id),
    received_at   DATE          NOT NULL,
    received_by   UUID          REFERENCES users (id),
    note          TEXT,
    document_ids  TEXT          NOT NULL DEFAULT '[]',
    created_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_deliveries PRIMARY KEY (id)
);

CREATE TABLE fin_invoices (
    id                UUID           NOT NULL,
    expense_id        UUID           NOT NULL REFERENCES fin_expenses (id),
    supplier_id       UUID           REFERENCES fin_suppliers (id),
    number            VARCHAR(60)    NOT NULL,
    invoice_date      DATE           NOT NULL,
    amount            NUMERIC(19, 2) NOT NULL,
    document_id       UUID,
    gap_percent       NUMERIC(7, 2)  NOT NULL DEFAULT 0,
    entry_id          UUID           REFERENCES fin_journal_entries (id),
    recorded_by       UUID           REFERENCES users (id),
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_invoices PRIMARY KEY (id),
    CONSTRAINT ck_fin_invoices_amount CHECK (amount > 0)
);

-- Paiement (bon de commande) ou decaissement (petite depense, avance).
CREATE TABLE fin_payments (
    id                 UUID           NOT NULL,
    expense_id         UUID           NOT NULL REFERENCES fin_expenses (id),
    journal_id         UUID           NOT NULL REFERENCES fin_journals (id),
    method             VARCHAR(20)    NOT NULL,
    amount             NUMERIC(19, 2) NOT NULL,
    paid_at            DATE           NOT NULL,
    ordered_by         UUID           REFERENCES users (id),
    executed_by        UUID           REFERENCES users (id),
    proof_document_id  UUID,
    entry_id           UUID           REFERENCES fin_journal_entries (id),
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_payments PRIMARY KEY (id),
    CONSTRAINT ck_fin_payments_method CHECK (method IN ('TRANSFER', 'CHEQUE', 'CASH', 'MOBILE_MONEY')),
    CONSTRAINT ck_fin_payments_amount CHECK (amount > 0)
);

CREATE TABLE fin_justifications (
    id               UUID           NOT NULL,
    expense_id       UUID           NOT NULL REFERENCES fin_expenses (id),
    lines_json       TEXT           NOT NULL DEFAULT '[]',
    returned_amount  NUMERIC(19, 2) NOT NULL DEFAULT 0,
    submitted_by     UUID           REFERENCES users (id),
    submitted_at     TIMESTAMPTZ    NOT NULL DEFAULT now(),
    checked_by       UUID           REFERENCES users (id),
    checked_at       TIMESTAMPTZ,
    CONSTRAINT pk_fin_justifications PRIMARY KEY (id),
    CONSTRAINT uq_fin_justifications_expense UNIQUE (expense_id),
    CONSTRAINT ck_fin_justifications_returned CHECK (returned_amount >= 0)
);

-- 6. Trace des etapes (R11) : jamais modifiee ni supprimee ---------------------------------------

CREATE TABLE fin_expense_events (
    id            UUID          NOT NULL,
    expense_id    UUID          NOT NULL REFERENCES fin_expenses (id),
    action        VARCHAR(40)   NOT NULL,
    from_status   VARCHAR(30),
    to_status     VARCHAR(30),
    actor_id      UUID          REFERENCES users (id),
    comment       TEXT,
    document_ids  TEXT          NOT NULL DEFAULT '[]',
    occurred_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT pk_fin_expense_events PRIMARY KEY (id)
);

CREATE INDEX idx_fin_expense_events_expense ON fin_expense_events (expense_id, occurred_at);

CREATE FUNCTION fin_protect_expense_events() RETURNS trigger AS $$
BEGIN
    RAISE EXCEPTION 'Trace des depenses : modification et suppression interdites';
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_fin_expense_events_protect
    BEFORE UPDATE OR DELETE ON fin_expense_events
    FOR EACH ROW EXECUTE FUNCTION fin_protect_expense_events();
