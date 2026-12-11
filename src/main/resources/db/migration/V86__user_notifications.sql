-- Notifications de workflow dans l'application : une ligne par destinataire.
-- Pas de donnees sensibles : un titre, un texte court et un lien vers l'objet.

create table user_notifications (
    id              uuid primary key,
    organization_id uuid not null references organizations(id) on delete cascade,
    recipient_id    uuid not null references users(id) on delete cascade,
    type            varchar(60)  not null,
    title           varchar(200) not null,
    body            varchar(500),
    link            varchar(300),
    entity_type     varchar(60),
    entity_id       uuid,
    actor_id        uuid references users(id) on delete set null,
    created_at      timestamptz  not null default now(),
    read_at         timestamptz
);

create index idx_user_notifications_inbox on user_notifications (recipient_id, created_at desc);
create index idx_user_notifications_unread on user_notifications (recipient_id) where read_at is null;
