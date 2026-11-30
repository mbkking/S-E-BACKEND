-- V8 : jetons de reinitialisation de mot de passe (usage unique, haches).

CREATE TABLE password_reset_tokens (
    id             UUID         NOT NULL,
    user_id        UUID         NOT NULL,
    token_hash     VARCHAR(64)  NOT NULL,
    expires_at     TIMESTAMPTZ  NOT NULL,
    used_at        TIMESTAMPTZ,
    requested_ip   VARCHAR(45),
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_password_reset_tokens PRIMARY KEY (id),
    CONSTRAINT uq_password_reset_tokens_token_hash UNIQUE (token_hash),
    CONSTRAINT fk_password_reset_tokens_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE RESTRICT,
    CONSTRAINT ck_password_reset_tokens_hash_hex CHECK (token_hash ~ '^[0-9a-f]{64}$'),
    CONSTRAINT ck_password_reset_tokens_expires_after_created CHECK (expires_at > created_at)
);

COMMENT ON TABLE password_reset_tokens IS 'Jetons de reset haches, usage unique, expires';
