-- Script SQL V14__create_indexes_and_constraints.sql du socle S&E.
CREATE INDEX ix_users_active ON users (active);
CREATE INDEX ix_users_locked_until ON users (locked_until);
CREATE INDEX ix_users_organization_id ON users (organization_id);

CREATE INDEX ix_user_role_assignments_role_id ON user_role_assignments (role_id);
CREATE INDEX ix_user_role_assignments_project_id ON user_role_assignments (project_id);
CREATE INDEX ix_user_role_assignments_organization_id ON user_role_assignments (organization_id);

CREATE INDEX ix_auth_sessions_user_revoked ON auth_sessions (user_id, revoked_at);
CREATE INDEX ix_refresh_tokens_family_id ON refresh_tokens (family_id);
CREATE INDEX ix_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX ix_refresh_tokens_session_id ON refresh_tokens (session_id);

CREATE INDEX ix_password_reset_tokens_user_id ON password_reset_tokens (user_id);
CREATE INDEX ix_login_attempts_identifier_occurred ON login_attempts (identifier_hash, occurred_at);
CREATE INDEX ix_login_attempts_occurred_at ON login_attempts (occurred_at);
CREATE INDEX ix_login_attempts_user_id ON login_attempts (user_id);

CREATE INDEX ix_audit_events_occurred_at ON audit_events (occurred_at);
CREATE INDEX ix_audit_events_actor_id ON audit_events (actor_id);
CREATE INDEX ix_audit_events_entity ON audit_events (entity_type, entity_id);
CREATE INDEX ix_audit_events_action ON audit_events (action);

ALTER TABLE auth_sessions
    ADD CONSTRAINT ck_auth_sessions_last_seen_after_created CHECK (last_seen_at >= created_at);

ALTER TABLE users
    ADD CONSTRAINT ck_users_phone_not_blank CHECK (phone IS NULL OR btrim(phone) <> '');

ALTER TABLE refresh_tokens
    ADD CONSTRAINT ck_refresh_tokens_replaced_by_self CHECK (replaced_by_id IS NULL OR replaced_by_id <> id);
