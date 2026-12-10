-- V75: budget prevu par activite (demande front M5, option A additive)
-- Montant prevu optionnel; le controle de somme se fait cote service (<= sous-composante).
ALTER TABLE project_activities
    ADD COLUMN IF NOT EXISTS planned_budget_amount NUMERIC(19, 2),
    ADD COLUMN IF NOT EXISTS planned_budget_currency VARCHAR(3);

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_project_activities_planned_budget_amount_non_negative') THEN
        ALTER TABLE project_activities
            ADD CONSTRAINT ck_project_activities_planned_budget_amount_non_negative
            CHECK (planned_budget_amount IS NULL OR planned_budget_amount >= 0);
    END IF;
END $$;
