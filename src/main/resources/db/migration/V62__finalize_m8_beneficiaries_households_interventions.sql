-- V62 : finalisation du module M8 (beneficiaires, menages, inscriptions,
-- interventions, doublons et historique).
--
-- Migration strictement additive : V30/V31 restent inchangees. Les nouvelles
-- colonnes sont nullables ou pourvues d'un defaut compatible avec les donnees
-- existantes. Les contraintes ne portent que sur les nouvelles valeurs
-- autorisees par le module finalise.

-- 1. Individus : statut, age de repli, vulnerabilite encadree, fusion.
ALTER TABLE beneficiaries ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE beneficiaries ADD COLUMN IF NOT EXISTS age_years INT;
ALTER TABLE beneficiaries ADD COLUMN IF NOT EXISTS vulnerability_category VARCHAR(40);
ALTER TABLE beneficiaries ADD COLUMN IF NOT EXISTS vulnerability_notes TEXT;
ALTER TABLE beneficiaries ADD COLUMN IF NOT EXISTS merged_into_id UUID;
ALTER TABLE beneficiaries ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE beneficiaries DROP CONSTRAINT IF EXISTS ck_beneficiaries_status;
ALTER TABLE beneficiaries ADD CONSTRAINT ck_beneficiaries_status
    CHECK (status IN ('ACTIVE','INACTIVE','MERGED'));
ALTER TABLE beneficiaries DROP CONSTRAINT IF EXISTS ck_beneficiaries_age;
ALTER TABLE beneficiaries ADD CONSTRAINT ck_beneficiaries_age
    CHECK (age_years IS NULL OR (age_years >= 0 AND age_years <= 150));
ALTER TABLE beneficiaries DROP CONSTRAINT IF EXISTS ck_beneficiaries_vulnerability;
ALTER TABLE beneficiaries ADD CONSTRAINT ck_beneficiaries_vulnerability
    CHECK (vulnerability_category IS NULL OR vulnerability_category IN
        ('NONE','DISABILITY','CHRONIC_ILLNESS','PREGNANCY','ELDERLY','CHILD','OTHER'));
ALTER TABLE beneficiaries DROP CONSTRAINT IF EXISTS fk_beneficiaries_merged_into;
ALTER TABLE beneficiaries ADD CONSTRAINT fk_beneficiaries_merged_into
    FOREIGN KEY (merged_into_id) REFERENCES beneficiaries(id) ON DELETE SET NULL;

-- 2. Menages : chef rattache a un individu, statut et notes.
ALTER TABLE households ADD COLUMN IF NOT EXISTS head_beneficiary_id UUID;
ALTER TABLE households ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE households ADD COLUMN IF NOT EXISTS notes TEXT;
ALTER TABLE households ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE households DROP CONSTRAINT IF EXISTS ck_households_status;
ALTER TABLE households ADD CONSTRAINT ck_households_status
    CHECK (status IN ('ACTIVE','INACTIVE','DISSOLVED'));
ALTER TABLE households DROP CONSTRAINT IF EXISTS fk_households_head_beneficiary;
ALTER TABLE households ADD CONSTRAINT fk_households_head_beneficiary
    FOREIGN KEY (head_beneficiary_id) REFERENCES beneficiaries(id) ON DELETE SET NULL;

-- 3. Membres : relations encadrees (les valeurs historiques restent valides).
ALTER TABLE household_members DROP CONSTRAINT IF EXISTS ck_household_members_relationship;
ALTER TABLE household_members ADD CONSTRAINT ck_household_members_relationship
    CHECK (relationship IS NULL OR relationship IN
        ('HEAD','SPOUSE','CHILD','PARENT','SIBLING','GRANDCHILD','OTHER','MEMBER'));

-- 4. Inscriptions projet : statut, type, categorie, zone, sortie.
ALTER TABLE beneficiary_projects ADD COLUMN IF NOT EXISTS status VARCHAR(30) NOT NULL DEFAULT 'ACTIVE';
ALTER TABLE beneficiary_projects ADD COLUMN IF NOT EXISTS beneficiary_type VARCHAR(40);
ALTER TABLE beneficiary_projects ADD COLUMN IF NOT EXISTS category VARCHAR(60);
ALTER TABLE beneficiary_projects ADD COLUMN IF NOT EXISTS zone_id UUID;
ALTER TABLE beneficiary_projects ADD COLUMN IF NOT EXISTS exit_date DATE;
ALTER TABLE beneficiary_projects ADD COLUMN IF NOT EXISTS notes TEXT;
ALTER TABLE beneficiary_projects ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE beneficiary_projects DROP CONSTRAINT IF EXISTS ck_beneficiary_projects_status;
ALTER TABLE beneficiary_projects ADD CONSTRAINT ck_beneficiary_projects_status
    CHECK (status IN ('ACTIVE','EXITED','MERGED'));
ALTER TABLE beneficiary_projects DROP CONSTRAINT IF EXISTS ck_beneficiary_projects_type;
ALTER TABLE beneficiary_projects ADD CONSTRAINT ck_beneficiary_projects_type
    CHECK (beneficiary_type IS NULL OR beneficiary_type IN
        ('INDIVIDUAL','HOUSEHOLD_HEAD','HOUSEHOLD_MEMBER','OTHER'));
ALTER TABLE beneficiary_projects DROP CONSTRAINT IF EXISTS fk_beneficiary_projects_zone;
ALTER TABLE beneficiary_projects ADD CONSTRAINT fk_beneficiary_projects_zone
    FOREIGN KEY (zone_id) REFERENCES project_zones(id) ON DELETE SET NULL;

-- 5. Interventions : zone, responsable, horodatages de workflow, motif de rejet.
ALTER TABLE interventions ADD COLUMN IF NOT EXISTS zone_id UUID;
ALTER TABLE interventions ADD COLUMN IF NOT EXISTS responsible_user_id UUID;
ALTER TABLE interventions ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMPTZ;
ALTER TABLE interventions ADD COLUMN IF NOT EXISTS validated_at TIMESTAMPTZ;
ALTER TABLE interventions ADD COLUMN IF NOT EXISTS validated_by UUID;
ALTER TABLE interventions ADD COLUMN IF NOT EXISTS rejection_reason TEXT;
ALTER TABLE interventions ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

ALTER TABLE interventions DROP CONSTRAINT IF EXISTS fk_interventions_zone;
ALTER TABLE interventions ADD CONSTRAINT fk_interventions_zone
    FOREIGN KEY (zone_id) REFERENCES project_zones(id) ON DELETE SET NULL;
ALTER TABLE interventions DROP CONSTRAINT IF EXISTS fk_interventions_responsible;
ALTER TABLE interventions ADD CONSTRAINT fk_interventions_responsible
    FOREIGN KEY (responsible_user_id) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE interventions DROP CONSTRAINT IF EXISTS fk_interventions_validated_by;
ALTER TABLE interventions ADD CONSTRAINT fk_interventions_validated_by
    FOREIGN KEY (validated_by) REFERENCES users(id) ON DELETE SET NULL;
ALTER TABLE interventions DROP CONSTRAINT IF EXISTS ck_interventions_quantity;
ALTER TABLE interventions ADD CONSTRAINT ck_interventions_quantity
    CHECK (quantity IS NULL OR quantity >= 0);

-- 6. Doublons : raisons du score, survivant et source fusionnee.
ALTER TABLE duplicate_cases ADD COLUMN IF NOT EXISTS score_reasons JSONB NOT NULL DEFAULT '[]'::jsonb;
ALTER TABLE duplicate_cases ADD COLUMN IF NOT EXISTS survivor_id UUID;
ALTER TABLE duplicate_cases ADD COLUMN IF NOT EXISTS merged_beneficiary_id UUID;
ALTER TABLE duplicate_cases ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();

ALTER TABLE duplicate_cases DROP CONSTRAINT IF EXISTS fk_duplicate_cases_survivor;
ALTER TABLE duplicate_cases ADD CONSTRAINT fk_duplicate_cases_survivor
    FOREIGN KEY (survivor_id) REFERENCES beneficiaries(id) ON DELETE SET NULL;
ALTER TABLE duplicate_cases DROP CONSTRAINT IF EXISTS fk_duplicate_cases_merged;
ALTER TABLE duplicate_cases ADD CONSTRAINT fk_duplicate_cases_merged
    FOREIGN KEY (merged_beneficiary_id) REFERENCES beneficiaries(id) ON DELETE SET NULL;
ALTER TABLE duplicate_cases DROP CONSTRAINT IF EXISTS ck_duplicate_cases_distinct;
ALTER TABLE duplicate_cases ADD CONSTRAINT ck_duplicate_cases_distinct
    CHECK (beneficiary_id <> candidate_beneficiary_id);

-- 7. Historique append-only des individus, menages, inscriptions,
--    interventions et decisions de doublons.
CREATE TABLE IF NOT EXISTS beneficiary_history (
    id UUID PRIMARY KEY,
    organization_id UUID NOT NULL,
    subject_type VARCHAR(30) NOT NULL,
    subject_id UUID NOT NULL,
    action VARCHAR(60) NOT NULL,
    details JSONB NOT NULL DEFAULT '{}'::jsonb,
    actor_id UUID,
    occurred_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_beneficiary_history_org FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT fk_beneficiary_history_actor FOREIGN KEY (actor_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_beneficiary_history_subject CHECK (subject_type IN
        ('BENEFICIARY','HOUSEHOLD','BENEFICIARY_PROJECT','INTERVENTION','DUPLICATE_CASE'))
);

-- 8. Index de lecture, de perimetre et de comptage.
CREATE INDEX IF NOT EXISTS idx_beneficiaries_org_status ON beneficiaries(organization_id, status);
CREATE INDEX IF NOT EXISTS idx_beneficiaries_org_village ON beneficiaries(organization_id, village_id);
CREATE INDEX IF NOT EXISTS idx_households_org_status ON households(organization_id, status);
CREATE INDEX IF NOT EXISTS idx_household_members_active ON household_members(household_id, active);
CREATE INDEX IF NOT EXISTS idx_household_members_beneficiary_active ON household_members(beneficiary_id, active);
CREATE INDEX IF NOT EXISTS idx_beneficiary_projects_beneficiary_status ON beneficiary_projects(beneficiary_id, status);
CREATE INDEX IF NOT EXISTS idx_beneficiary_projects_project_status ON beneficiary_projects(project_id, status);
CREATE INDEX IF NOT EXISTS idx_interventions_project_status_date ON interventions(project_id, status, occurred_at);
CREATE INDEX IF NOT EXISTS idx_interventions_household ON interventions(household_id);
CREATE INDEX IF NOT EXISTS idx_duplicate_cases_status ON duplicate_cases(organization_id, status);
CREATE INDEX IF NOT EXISTS idx_beneficiary_history_subject ON beneficiary_history(subject_type, subject_id, occurred_at);
CREATE INDEX IF NOT EXISTS idx_beneficiary_history_org ON beneficiary_history(organization_id, occurred_at);

-- 9. Historique append-only : aucune modification ni suppression applicative.
CREATE OR REPLACE FUNCTION prevent_beneficiary_history_mutation()
RETURNS TRIGGER AS $$
BEGIN
    RAISE EXCEPTION 'beneficiary_history est append-only';
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_beneficiary_history_no_update ON beneficiary_history;
CREATE TRIGGER trg_beneficiary_history_no_update
    BEFORE UPDATE ON beneficiary_history
    FOR EACH ROW EXECUTE FUNCTION prevent_beneficiary_history_mutation();

DROP TRIGGER IF EXISTS trg_beneficiary_history_no_delete ON beneficiary_history;
CREATE TRIGGER trg_beneficiary_history_no_delete
    BEFORE DELETE ON beneficiary_history
    FOR EACH ROW EXECUTE FUNCTION prevent_beneficiary_history_mutation();
