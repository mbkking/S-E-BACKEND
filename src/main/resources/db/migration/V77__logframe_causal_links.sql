-- V77: liens causaux entre resultats du cadre logique (M02, option B)
CREATE TABLE IF NOT EXISTS logframe_causal_links (
    id UUID PRIMARY KEY,
    logframe_id UUID NOT NULL REFERENCES logframes (id) ON DELETE CASCADE,
    source_result_id UUID NOT NULL REFERENCES logframe_results (id) ON DELETE CASCADE,
    target_result_id UUID NOT NULL REFERENCES logframe_results (id) ON DELETE CASCADE,
    link_type VARCHAR(50) NOT NULL DEFAULT 'CONTRIBUE_A',
    description TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    created_by UUID REFERENCES users (id),
    CONSTRAINT ck_logframe_causal_links_distinct CHECK (source_result_id <> target_result_id)
);

CREATE UNIQUE INDEX IF NOT EXISTS uq_logframe_causal_links
    ON logframe_causal_links (source_result_id, target_result_id, link_type);
CREATE INDEX IF NOT EXISTS ix_logframe_causal_links_logframe
    ON logframe_causal_links (logframe_id);
CREATE INDEX IF NOT EXISTS ix_logframe_causal_links_source
    ON logframe_causal_links (source_result_id);
CREATE INDEX IF NOT EXISTS ix_logframe_causal_links_target
    ON logframe_causal_links (target_result_id);
