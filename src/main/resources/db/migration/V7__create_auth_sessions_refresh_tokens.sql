-- V7 : sessions d authentification et refresh tokens opaques rotatifs.
-- Les jetons ne sont jamais stockes en clair : seul le SHA-256 hexadecimal est conserve.

CREATE TABLE auth_sessions (
    id              UUID         NOT NULL,
    user_id         UUID         NOT NULL,
    device_id       VARCHAR(100),
    ip              VARCHAR(45),
    user_agent      VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    last_seen_at    TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at      TIMESTAMPTZ  NOT NULL,
    revoked_at      TIMESTAMPTZ,
    revoked_reason  VARCHAR(200),
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_auth_sessions PRIMARY KEY (id),
    CONSTRAINT fk_auth_sessions_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT ck_auth_sessions_expires_after_created CHECK (expires_at > created_at),
    CONSTRAINT ck_auth_sessions_version_non_negative CHECK (version >= 0)
);

CREATE TABLE refresh_tokens (
    id              UUID         NOT NULL,
    session_id      UUID         NOT NULL,
    user_id         UUID         NOT NULL,
    token_hash      VARCHAR(64)  NOT NULL,
    family_id       UUID         NOT NULL,
    expires_at      TIMESTAMPTZ  NOT NULL,
    used_at         TIMESTAMPTZ,
    revoked_at      TIMESTAMPTZ,
    replaced_by_id  UUID,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    version         BIGINT       NOT NULL DEFAULT 0,
    CONSTRAINT pk_refresh_tokens PRIMARY KEY (id),
    CONSTRAINT uq_refresh_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_refresh_tokens_session FOREIGN KEY (session_id) REFERENCES auth_sessions (id) ON DELETE RESTRICT,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT fk_refresh_tokens_replaced_by FOREIGN KEY (replaced_by_id) REFERENCES refresh_tokens (id) ON DELETE RESTRICT,
    CONSTRAINT ck_refresh_tokens_hash_hex CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_refresh_tokens_expires_after_created CHECK (expires_at > created_at),
    CONSTRAINT ck_refresh_tokens_version_non_negative CHECK (version >= 0)
);

COMMENT ON TABLE auth_sessions IS 'Session par contexte/appareil ; plusieurs refresh tokens par session';
COMMENT ON TABLE refresh_tokens IS 'Refresh tokens opaques haches SHA-256, rotation a usage unique';
COMMENT ON COLUMN refresh_tokens.family_id IS 'Famille de rotation ; reutilisation detectee = revocation de la famille';
