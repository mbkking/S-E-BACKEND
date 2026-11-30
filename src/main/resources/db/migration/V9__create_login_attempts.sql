-- V9 : tentatives de connexion pour rate limiting, verrouillage et investigation.
-- L identifiant est hache ; aucune donnee nominative en clair n est necessaire.

CREATE TABLE login_attempts (
    id               UUID         NOT NULL,
    user_id          UUID,
    identifier_hash  VARCHAR(64)  NOT NULL,
    ip               VARCHAR(45),
    user_agent       VARCHAR(500),
    successful       BOOLEAN      NOT NULL,
    failure_reason   VARCHAR(100),
    occurred_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_login_attempts PRIMARY KEY (id),
    CONSTRAINT fk_login_attempts_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT
);

COMMENT ON TABLE login_attempts IS 'Journal des tentatives de connexion ; identifiant hache';
