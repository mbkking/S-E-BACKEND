-- V10 : journal d audit append-only, correlationne aux requetes.
-- actor_id est une reference logique volontairement sans FK bloquante.

CREATE TABLE audit_events (
    id              UUID         NOT NULL,
    occurred_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    request_id      VARCHAR(100),
    correlation_id  VARCHAR(100),
    actor_id        UUID,
    actor_type      VARCHAR(30)  NOT NULL,
    action          VARCHAR(100) NOT NULL,
    entity_type     VARCHAR(100),
    entity_id       VARCHAR(100),
    outcome         VARCHAR(20)  NOT NULL,
    reason          VARCHAR(500),
    before_data     JSONB,
    after_data      JSONB,
    ip              VARCHAR(45),
    user_agent      VARCHAR(500),
    error_code      VARCHAR(100),
    CONSTRAINT pk_audit_events PRIMARY KEY (id),
    CONSTRAINT ck_audit_events_actor_type_not_blank CHECK (btrim(actor_type) <> ''),
    CONSTRAINT ck_audit_events_action_not_blank CHECK (btrim(action) <> ''),
    CONSTRAINT ck_audit_events_outcome_not_blank CHECK (btrim(outcome) <> '')
);

COMMENT ON TABLE audit_events IS 'Journal d audit immuable ; UPDATE et DELETE interdits par trigger (V11)';
COMMENT ON COLUMN audit_events.before_data IS 'Etat avant minimise, sans secret ni donnee nominative inutile';
COMMENT ON COLUMN audit_events.after_data IS 'Etat apres minimise, sans secret ni donnee nominative inutile';
