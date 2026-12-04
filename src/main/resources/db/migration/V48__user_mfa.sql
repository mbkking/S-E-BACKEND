-- Migration V48 : MFA TOTP minimal (A2.7).
CREATE TABLE user_mfa (
    user_id UUID PRIMARY KEY REFERENCES users(id),
    secret VARCHAR(128) NOT NULL,
    enabled BOOLEAN NOT NULL DEFAULT FALSE,
    verified_at TIMESTAMP,
    recovery_code_hashes TEXT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
