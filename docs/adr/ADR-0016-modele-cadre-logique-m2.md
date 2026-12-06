<!-- Document ADR-0016-modele-cadre-logique-m2.md : decisions de modele pour le module M2 cadre logique. -->
# ADR-0016 — Modèle cadre logique M2

**Statut :** Accepté (implémenté en V54)  
**Date :** 2026-12-02 (révision 2026-12-06)  
**Sources :** Catalogue API §3 p.12-13 ; CDC BF-M2-01..05 ; dépendances M1/M3/M9.

## Contexte

M2 nécessite des cadres logiques versionnés par projet, des résultats hiérarchiques (IMPACT/EFFET/PRODUIT), des activités M1 distinctes, des liens vers objectifs M1, indicateurs M3 et risques M9, une théorie du changement, un workflow de validation/publication et un historique consultable.

M1, M3 et M9 existent dans le dépôt, mais M2 doit rester exploitable sans recréer leurs entités ni imposer une FK dure aux tables de ces modules.

## Décisions

1. **Versioning** : `logframes` porte `project_id`, `version_number`, `status` (`DRAFT`, `SUBMITTED`, `VALIDATED`, `PUBLISHED`). Une seule version non publiée est autorisée par projet. La publication fige la version ; une nouvelle version brouillon est créée par copie d’une version publiée (`source_logframe_id`).

2. **Immutabilité publiée** : toute modification (cadre, résultats, hypothèses, liens) est refusée hors `DRAFT` avec `409 CONFLICT`. Les versions antérieures restent consultables.

3. **Résultats** : `logframe_results` porte code, intitulé, description, niveau, ordre, parent, responsable, période, statut (`PLANIFIE`/`EN_COURS`/`ATTEINT`/`ABANDONNE`) et sources de vérification. Contraintes : un seul IMPACT, IMPACT sans parent, EFFET rattaché à l’IMPACT, PRODUIT rattaché à un EFFET, code unique par version, dates cohérentes.

4. **Activité** : reste l’entité M1 `project_activities`. Le lien `logframe_result_activities` est une FK dure ; l’activité doit appartenir au même projet.

5. **Objectifs M1** : association par `logframe_result_objectives` avec FK dure vers `project_objectives` et contrôle du projet.

6. **Liens M3/M9** : `logframe_result_indicators.indicator_id` et `logframe_result_risks.risk_id` restent des UUID sans FK dure tant que M3/M9 n’exigent pas le contraire. Les identifiants sont conservés et restitués aux modules consommateurs.

7. **Théorie du changement** : portée par des champs TEXT sur `logframes` (`problem_statement`, `causes`, `expected_changes`, `result_chain`, `external_conditions`) et par les hypothèses typées (`HYPOTHESIS`/`EXTERNAL_CONDITION`) au niveau résultat. Aucune table redondante.

8. **Workflow** : `DRAFT → SUBMITTED → VALIDATED → PUBLISHED`. Retour/rejet motivé vers `DRAFT`. Séparation des tâches : le soumissionnaire ne peut pas valider son propre cadre. La publication re-vérifie la cohérence.

9. **Contrôles de soumission** : 1 IMPACT, chaîne complète, au moins 1 PRODUIT par EFFET, au moins 1 indicateur et des sources de vérification par PRODUIT, au moins une hypothèse ou condition externe.

10. **Historique** : table `logframe_history` append-only (création, modifications, liens, hypothèses, transitions, versions), avec acteur, motif et horodatage. Le `result_id` est mis à `NULL` si le résultat est supprimé.

11. **Export** : endpoint exposé ; `format=json` livré ; `pdf`/`xlsx` restent un stub `400` documenté.

## Conséquences

- M2 est autonome et versionné, sans coupler fortement les schémas M3/M9.
- Les consommateurs M3-M7 disposent d’identifiants stables et d’un historique.
- Une migration additive ultérieure pourra ajouter les FK M3/M9 sans casser les données existantes.
- La publication est transactionnelle, auditée et immuable.
