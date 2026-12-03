<!-- Document ADR-0019-modele-m5-suivi-execution-actions-correctives.md : decisions de modele pour le module M5. -->
# ADR-0019 — Modèle M5 suivi d'exécution et actions correctives

**Statut :** Proposé (à valider avant M5-E1)  
**Date :** 2026-12-03  
**Sources :** Catalogue API §6 p.812-919 ; dépendances M1 `project_activities`, M3 indicateurs.

## Contexte

M5 ajoute le suivi d'avancement physique des activités, la détection des retards/écarts, et les plans d'actions correctives. M1 expose déjà `project_activities` avec `quantity`, `unit`, `status='PLANNED'` (String, sans contrainte CHECK). M9 (risques) et M10 (documents) ne sont pas livrés.

## Décisions proposées

1. **Statuts activité** : introduire les statuts Catalogue M5 (`PLANIFIEE,AFFECTEE,EN_COURS,EN_RETARD,ACHEVEE,ANNULEE`) par migration additive. Mapper `PLANNED` existant vers `PLANIFIEE` en compatibilité lecture/écriture, sans casser M1.
2. **Progression activité** : table `activity_progress` avec quantité, unité, date, commentaire, preuves (JSONB UUIDs), statut workflow `DRAFT/SUBMITTED/VALIDATED/REJECTED`, version corrective.
3. **Calcul taux exécution** : si `project_activities.quantity` renseignée et unités comparables, `quantityCompleted/quantity*100`; sinon pourcentage manuel explicite (MVP) avec validation.
4. **Actions correctives** : table `corrective_actions` + `corrective_action_updates` append-only ; statuts à définir (ex. OPEN/IN_PROGRESS/DONE/CANCELLED) — À VALIDER.
5. **Liens externes non livrés** : `risk_id` et `evidence_document_ids` en références souples (UUID/JSONB), sans FK dure M9/M10.
6. **Séparation des concepts** : taux exécution physique M5 distinct du taux atteinte indicateur M3 ; endpoints/DTOs séparés.

## Conséquences

- Nécessite migration prudente des statuts activité M1.
- MVP borné sur normalisation unités et pondération avancée.
- Références M9/M10 à re-lier lors des modules concernés.
