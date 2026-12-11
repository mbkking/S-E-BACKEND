-- V80: normalisation type lien causal (M02, Lot 2)
ALTER TABLE logframe_causal_links
    DROP CONSTRAINT IF EXISTS ck_logframe_causal_links_type;
ALTER TABLE logframe_causal_links
    ADD CONSTRAINT ck_logframe_causal_links_type
    CHECK (link_type IN ('CONTRIBUE_A', 'DEPEND_DE', 'BLOQUE', 'RENFORCE'));
