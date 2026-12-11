-- V81: centre de notifications (Lot 3)
CREATE TABLE IF NOT EXISTS notifications (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL REFERENCES organizations (id),
    recipient_user_id UUID NOT NULL REFERENCES users (id),
    type VARCHAR(60) NOT NULL,
    title VARCHAR(255) NOT NULL,
    body TEXT,
    resource_type VARCHAR(60),
    resource_id UUID,
    read_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS ix_notifications_recipient_created ON notifications (recipient_user_id, created_at DESC);
CREATE INDEX IF NOT EXISTS ix_notifications_recipient_read ON notifications (recipient_user_id, read_at);
CREATE INDEX IF NOT EXISTS ix_notifications_org ON notifications (organization_id);
