-- V41 : lignage menages (A2.8).
CREATE TABLE IF NOT EXISTS household_lineage (
    id UUID PRIMARY KEY,
    source_household_id UUID NOT NULL,
    target_household_id UUID NOT NULL,
    member_id UUID,
    beneficiary_id UUID,
    event_type VARCHAR(30) NOT NULL,
    reason TEXT,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_household_lineage_source FOREIGN KEY (source_household_id) REFERENCES households(id),
    CONSTRAINT fk_household_lineage_target FOREIGN KEY (target_household_id) REFERENCES households(id)
);
CREATE INDEX IF NOT EXISTS idx_household_lineage_source ON household_lineage(source_household_id);
CREATE INDEX IF NOT EXISTS idx_household_lineage_target ON household_lineage(target_household_id);
