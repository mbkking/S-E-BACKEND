-- V79 : module M11 Gestion financiere, lot 1 « socle comptable ».
-- Specification : suivie_front/docs/cadrage/M11_SPEC_BACKEND.md (sections 2, 3.1, 3.6, 5, 11).
--
-- Plan de comptes, journaux, periodes, ecritures en partie double et lignes analytiques.
-- Regles portees par la base, en plus de l'application :
--   R5 une ecriture validee (POSTED) ne se modifie ni ne se supprime : on l'annule par une
--      extourne (declencheurs ci-dessous) ;
--   R6 chaque ligne est soit au debit, soit au credit (l'equilibre de l'ecriture est controle
--      par l'application avant validation) ;
--   R7 une periode CLOSED n'accepte plus d'ecriture (controle applicatif).
-- Les tables sont prefixees fin_ pour les distinguer de la chaine V72 (hors cadrage M11).

-- 1. Role comptable et droits du lot 1 --------------------------------------------------------

INSERT INTO roles (id, code, name, description, system, created_at, updated_at, version)
SELECT gen_random_uuid(), 'COMPTA', 'Comptable',
       'Impute, tient la caisse, execute les paiements et passe les ecritures (M11).', TRUE, NOW(), NOW(), 0
WHERE NOT EXISTS (SELECT 1 FROM roles WHERE code = 'COMPTA');

INSERT INTO permissions (id, code, description, resource, action, created_at)
SELECT gen_random_uuid(), p.code, p.description, p.resource, p.action, NOW()
FROM (VALUES
    ('finance:read', 'Lire la comptabilite, les budgets et les etats financiers', 'finance', 'read'),
    ('finance:settings', 'Parametrer le module financier (plan de comptes, journaux)', 'finance', 'settings'),
    ('journal:write', 'Saisir une ecriture manuelle (operations diverses)', 'journal', 'write'),
    ('journal:approve', 'Valider ou extourner une ecriture manuelle', 'journal', 'approve'),
    ('period:close', 'Cloturer une periode comptable', 'period', 'close')
) AS p(code, description, resource, action)
WHERE NOT EXISTS (SELECT 1 FROM permissions WHERE permissions.code = p.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES
    ('CP', 'finance:read'), ('COMPTA', 'finance:read'), ('FIN', 'finance:read'),
    ('COORD', 'finance:read'), ('DIR', 'finance:read'), ('SE', 'finance:read'),
    ('FIN', 'finance:settings'), ('DIR', 'finance:settings'),
    ('COMPTA', 'journal:write'),
    ('FIN', 'journal:approve'),
    ('FIN', 'period:close')
) AS m(role_code, permission_code)
JOIN roles r ON r.code = m.role_code
JOIN permissions p ON p.code = m.permission_code
WHERE NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 2. Plan de comptes -----------------------------------------------------------------------------

CREATE TABLE fin_accounts (
    id               UUID          NOT NULL,
    organization_id  UUID          NOT NULL REFERENCES organizations (id),
    number           VARCHAR(20)   NOT NULL,
    label            VARCHAR(255)  NOT NULL,
    account_class    SMALLINT      NOT NULL,
    parent_number    VARCHAR(20),
    kind             VARCHAR(20)   NOT NULL,
    is_reference     BOOLEAN       NOT NULL DEFAULT FALSE,
    active           BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_accounts PRIMARY KEY (id),
    CONSTRAINT uq_fin_accounts_number UNIQUE (organization_id, number),
    CONSTRAINT ck_fin_accounts_class CHECK (account_class BETWEEN 1 AND 9),
    CONSTRAINT ck_fin_accounts_number CHECK (number ~ '^[1-9][0-9]{1,19}$'),
    CONSTRAINT ck_fin_accounts_kind CHECK (kind IN ('BALANCE_SHEET', 'EXPENSE', 'INCOME', 'SPECIAL'))
);

-- 3. Journaux ------------------------------------------------------------------------------------

CREATE TABLE fin_journals (
    id                   UUID          NOT NULL,
    organization_id      UUID          NOT NULL REFERENCES organizations (id),
    code                 VARCHAR(10)   NOT NULL,
    label                VARCHAR(100)  NOT NULL,
    type                 VARCHAR(20)   NOT NULL,
    -- Compte de tresorerie (lot 3) : obligatoire pour BANK et CASH une fois la tresorerie livree.
    treasury_account_id  UUID,
    next_number          INTEGER       NOT NULL DEFAULT 1,
    active               BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version              BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_journals PRIMARY KEY (id),
    CONSTRAINT uq_fin_journals_code UNIQUE (organization_id, code),
    CONSTRAINT ck_fin_journals_type CHECK (type IN ('PURCHASES', 'BANK', 'CASH', 'MISC')),
    CONSTRAINT ck_fin_journals_next CHECK (next_number >= 1)
);

-- 4. Periodes ------------------------------------------------------------------------------------

CREATE TABLE fin_fiscal_periods (
    id               UUID          NOT NULL,
    organization_id  UUID          NOT NULL REFERENCES organizations (id),
    year             SMALLINT      NOT NULL,
    month            SMALLINT      NOT NULL,
    status           VARCHAR(10)   NOT NULL DEFAULT 'OPEN',
    closed_at        TIMESTAMPTZ,
    closed_by        UUID          REFERENCES users (id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_fiscal_periods PRIMARY KEY (id),
    CONSTRAINT uq_fin_fiscal_periods UNIQUE (organization_id, year, month),
    CONSTRAINT ck_fin_fiscal_periods_month CHECK (month BETWEEN 1 AND 12),
    CONSTRAINT ck_fin_fiscal_periods_status CHECK (status IN ('OPEN', 'CLOSED'))
);

-- 5. Ecritures et lignes ------------------------------------------------------------------------

CREATE TABLE fin_journal_entries (
    id               UUID          NOT NULL,
    organization_id  UUID          NOT NULL REFERENCES organizations (id),
    journal_id       UUID          NOT NULL REFERENCES fin_journals (id),
    -- Attribue a la validation seulement : numerotation continue, sans trou (R5).
    number           VARCHAR(40),
    entry_date       DATE          NOT NULL,
    label            VARCHAR(255)  NOT NULL,
    currency         VARCHAR(3)    NOT NULL,
    source_type      VARCHAR(30)   NOT NULL DEFAULT 'MANUAL',
    source_id        UUID,
    status           VARCHAR(10)   NOT NULL DEFAULT 'DRAFT',
    reversal_of      UUID          REFERENCES fin_journal_entries (id),
    reversed_by      UUID          REFERENCES fin_journal_entries (id),
    document_ids     TEXT          NOT NULL DEFAULT '[]',
    created_by       UUID          REFERENCES users (id) ON DELETE SET NULL,
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    posted_by        UUID          REFERENCES users (id) ON DELETE SET NULL,
    posted_at        TIMESTAMPTZ,
    updated_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version          BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_fin_journal_entries PRIMARY KEY (id),
    CONSTRAINT uq_fin_journal_entries_number UNIQUE (organization_id, number),
    CONSTRAINT ck_fin_journal_entries_status CHECK (status IN ('DRAFT', 'POSTED')),
    CONSTRAINT ck_fin_journal_entries_posted CHECK (status = 'DRAFT' OR (number IS NOT NULL AND posted_at IS NOT NULL))
);

CREATE INDEX idx_fin_entries_org_date ON fin_journal_entries (organization_id, entry_date);
CREATE INDEX idx_fin_entries_journal ON fin_journal_entries (journal_id, entry_date);
CREATE INDEX idx_fin_entries_source ON fin_journal_entries (source_type, source_id);

CREATE TABLE fin_journal_lines (
    id               UUID           NOT NULL,
    entry_id         UUID           NOT NULL REFERENCES fin_journal_entries (id) ON DELETE CASCADE,
    line_no          SMALLINT       NOT NULL,
    account_id       UUID           NOT NULL REFERENCES fin_accounts (id),
    debit            NUMERIC(19, 2) NOT NULL DEFAULT 0,
    credit           NUMERIC(19, 2) NOT NULL DEFAULT 0,
    label            VARCHAR(255),
    project_id       UUID           REFERENCES projects (id),
    component_id     UUID,
    subcomponent_id  UUID,
    activity_id      UUID,
    donor_id         UUID,
    zone_id          UUID,
    budget_line_id   UUID,
    CONSTRAINT pk_fin_journal_lines PRIMARY KEY (id),
    CONSTRAINT uq_fin_journal_lines_no UNIQUE (entry_id, line_no),
    CONSTRAINT ck_fin_journal_lines_amounts CHECK (debit >= 0 AND credit >= 0 AND ((debit > 0) <> (credit > 0)))
);

CREATE INDEX idx_fin_lines_account ON fin_journal_lines (account_id);
CREATE INDEX idx_fin_lines_project ON fin_journal_lines (project_id);

-- 6. Immutabilite des ecritures validees (R5) ----------------------------------------------------

CREATE FUNCTION fin_protect_posted_entry() RETURNS trigger AS $$
BEGIN
    IF TG_OP = 'DELETE' THEN
        IF OLD.status = 'POSTED' THEN
            RAISE EXCEPTION 'Ecriture validee : suppression interdite (extourne requise)';
        END IF;
        RETURN OLD;
    END IF;
    -- Seul changement admis sur une ecriture validee : la marquer extournee.
    IF OLD.status = 'POSTED' AND (
        NEW.status IS DISTINCT FROM OLD.status OR NEW.number IS DISTINCT FROM OLD.number
        OR NEW.entry_date IS DISTINCT FROM OLD.entry_date OR NEW.journal_id IS DISTINCT FROM OLD.journal_id
        OR NEW.label IS DISTINCT FROM OLD.label OR NEW.currency IS DISTINCT FROM OLD.currency
        OR (OLD.reversed_by IS NOT NULL AND NEW.reversed_by IS DISTINCT FROM OLD.reversed_by)
    ) THEN
        RAISE EXCEPTION 'Ecriture validee : modification interdite (extourne requise)';
    END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_fin_entries_protect
    BEFORE UPDATE OR DELETE ON fin_journal_entries
    FOR EACH ROW EXECUTE FUNCTION fin_protect_posted_entry();

CREATE FUNCTION fin_protect_posted_lines() RETURNS trigger AS $$
DECLARE
    entry_status VARCHAR(10);
BEGIN
    SELECT status INTO entry_status FROM fin_journal_entries
    WHERE id = COALESCE(NEW.entry_id, OLD.entry_id);
    IF entry_status = 'POSTED' THEN
        RAISE EXCEPTION 'Ecriture validee : lignes non modifiables (extourne requise)';
    END IF;
    IF TG_OP = 'DELETE' THEN RETURN OLD; END IF;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER trg_fin_lines_protect
    BEFORE INSERT OR UPDATE OR DELETE ON fin_journal_lines
    FOR EACH ROW EXECUTE FUNCTION fin_protect_posted_lines();
