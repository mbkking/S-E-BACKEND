-- Source des donnees d'un indicateur. Quand le systeme connait deja le chiffre, l'indicateur le
-- calcule lui-meme au lieu d'une saisie qui pourrait le contredire :
--   MANUAL            : mesures saisies puis validees (enquetes, observations) ;
--   BENEFICIARIES     : beneficiaires distincts ayant une intervention validee (registre) ;
--   ACTIVITY_PROGRESS : avancement valide d'une activite du projet.
ALTER TABLE indicators
    ADD COLUMN data_source VARCHAR(30) NOT NULL DEFAULT 'MANUAL',
    ADD COLUMN source_activity_id UUID REFERENCES project_activities (id),
    ADD COLUMN source_intervention_type VARCHAR(100);

ALTER TABLE indicators
    ADD CONSTRAINT ck_indicators_data_source
        CHECK (data_source IN ('MANUAL', 'BENEFICIARIES', 'ACTIVITY_PROGRESS')),
    ADD CONSTRAINT ck_indicators_progress_activity
        CHECK (data_source <> 'ACTIVITY_PROGRESS' OR source_activity_id IS NOT NULL);
