-- V78 : connecteurs de collecte KoboToolbox et ODK Central (retour d'integration B43).
--
-- Un connecteur relie un formulaire source (asset Kobo, formulaire ODK Central) a un
-- formulaire BINOV publie du meme projet. Le serveur recupere les nouvelles soumissions
-- (manuellement ou periodiquement) et les cree comme collectes soumises, a valider.
--
-- Le jeton d'API (Kobo) ou le mot de passe (ODK Central) est chiffre (AES-GCM, SecretCipher)
-- et ne transite jamais vers le front. Droits : import:read (lecture), import:collections
-- (gestion et synchronisation), deja attribues a SE, CP et COORD (V76).

CREATE TABLE collection_connectors (
    id                UUID          NOT NULL,
    organization_id   UUID          NOT NULL REFERENCES organizations (id),
    project_id        UUID          NOT NULL REFERENCES projects (id) ON DELETE CASCADE,
    form_id           UUID          NOT NULL REFERENCES forms (id) ON DELETE CASCADE,
    name              VARCHAR(160)  NOT NULL,
    provider          VARCHAR(20)   NOT NULL,
    server_url        VARCHAR(500)  NOT NULL,
    source_ref        VARCHAR(200)  NOT NULL,
    username          VARCHAR(200),
    secret_encrypted  TEXT          NOT NULL,
    field_mapping     TEXT          NOT NULL DEFAULT '{}',
    active            BOOLEAN       NOT NULL DEFAULT TRUE,
    auto_sync         BOOLEAN       NOT NULL DEFAULT FALSE,
    last_sync_at      TIMESTAMPTZ,
    last_cursor       VARCHAR(80),
    last_status       VARCHAR(20),
    last_message      TEXT,
    last_imported     INTEGER       NOT NULL DEFAULT 0,
    last_duplicates   INTEGER       NOT NULL DEFAULT 0,
    last_errors       INTEGER       NOT NULL DEFAULT 0,
    created_by        UUID          REFERENCES users (id) ON DELETE SET NULL,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    version           BIGINT        NOT NULL DEFAULT 0,
    CONSTRAINT pk_collection_connectors PRIMARY KEY (id),
    CONSTRAINT ck_collection_connectors_provider CHECK (provider IN ('KOBO', 'ODK_CENTRAL')),
    CONSTRAINT ck_collection_connectors_status CHECK (last_status IS NULL OR last_status IN ('SUCCESS', 'PARTIAL', 'FAILED'))
);

CREATE INDEX idx_collection_connectors_project ON collection_connectors (project_id);
CREATE INDEX idx_collection_connectors_auto ON collection_connectors (active, auto_sync);
