<!-- Document M5_SUIVI_EXECUTION_ACTIONS_CORRECTIVES_CADRAGE.md : cadrage du Module 5 Suivi de l'exécution et actions correctives. -->
# Cadrage — Module 5 (M5) Suivi de l'exécution et actions correctives

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M5 — Suivi de l'exécution et actions correctives |
| Branche | `m5-suivi-execution-actions-correctives` |
| Statut | FINALISÉ (M5-FINAL, 2026-12-06) |
| Date | 2026-12-03 (finalisation 2026-12-06) |
| Sources | `Catalogue_API.pdf` §6 p.812-919 ; dépendances M1 (project_activities), M3 (indicateurs, distinction taux), M7 (recommandations), M9 (risques), M10 (documents) |
| Dépendances | M1 TESTÉ (activités/projet), M3 TESTÉ (indicateurs/taux atteinte), M7/M9 livrés (références souples) |
| Migration | V24/V25 (socle) + **V57** (finalisation additive) |

## 2. Objectif (SOURCE Catalogue §6)

Comparer planification, réalisations et échéances par activité ; suivre statuts et avancement physique ; détecter retards/écarts ; gérer les plans correctifs traçables.

## 3. Règles métier (SOURCE Catalogue §6)

| Réf. | Règle | Implémentation |
|---|---|---|
| M5-R1 | Statuts activité : `PLANIFIEE, AFFECTEE, EN_COURS, EN_RETARD, ACHEVEE, ANNULEE` | V24 + mapping `PLANNED` ; transitions automatiques dans `ExecutionService` |
| M5-R2 | Taux d'exécution = quantité validée / quantité planifiée × 100 si quantités comparables | `ExecutionService.computeRate`, unité cohérente |
| M5-R3 | Si quantités non comparables, méthode d'avancement pondéré documentée et versionnée | MVP : pondération `project_activities.weight` (défaut 1) au niveau composante/projet |
| M5-R4 | Taux d'atteinte indicateur ≠ taux d'exécution physique activité/projet | séparation API/calculs, aucun calcul M3 réutilisé |
| M5-R5 | Plan correctif : motif, action, responsable, échéance, statut, lien vers activité/risque | `corrective_actions` + `recommendation_id` |
| M5-R6 | Correction brouillon/non validé possible ; sinon version corrective | `DRAFT` modifiable, `VALIDATED` immuable, `POST /progress/{id}/corrective` |
| M5-R7 | Validation avancement terrain par SUP/CHEF DE PROJET habilité | `progress:validate` + workflow `SUBMITTED` |
| M5-R8 | Une activité achevée respecte les conditions métier | quantité validée ≥ planifiée, jalons terminés, cohérence exposée en variance |
| M5-R9 | Chaque transition est contrôlée et historisée | `@PreAuthorize`, `ScopeGuard`, audit, `corrective_action_updates` |
| M5-R10 | Missions terrain complètes et validées | V57 + workflow `PLANNED → IN_PROGRESS → DONE → VALIDATED` |

## 4. Endpoints

| Méthode | Endpoint | Fonction | Droits |
|---:|---|---|---|
| GET | `/projects/{projectId}/execution` | synthèse exécution (activités, composantes, taux, retards, blocages) | `execution:read` |
| GET | `/activities/{activityId}/progress` | historique avancement et preuves | `progress:read` |
| POST | `/activities/{activityId}/progress` | déclarer quantité, unité, date, commentaire, preuves | `progress:create` |
| PATCH | `/progress/{progressId}` | corriger un brouillon / rejeté | `progress:update` |
| POST | `/progress/{progressId}/submit` | soumettre pour validation | `progress:create` |
| POST | `/progress/{progressId}/validate` | valider un avancement soumis | `progress:validate` |
| POST | `/progress/{progressId}/reject` | rejeter avec motif obligatoire | `progress:validate` |
| POST | `/progress/{progressId}/corrective` | créer une version corrective | `progress:create` |
| GET | `/activities/{activityId}/timeline` | jalons, dates prévues/réelles, avancements | `progress:read` |
| GET | `/activities/overdue` | retards par projet/zone/responsable | `execution:read` |
| GET | `/projects/{projectId}/execution/variance` | écarts planning/réalisation, causes, actions | `execution:read` |
| POST | `/corrective-actions` | créer une action corrective | `corrective_action:create` |
| GET | `/corrective-actions` | filtres projectId/status/ownerId/activityId/riskId/recommendationId/dueBefore | `corrective_action:read` |
| GET | `/corrective-actions/{id}` | détail + historique append-only | `corrective_action:read` |
| PATCH | `/corrective-actions/{id}` | modifier avant clôture | `corrective_action:update` |
| POST | `/corrective-actions/{id}/assign` | affecter un responsable | `corrective_action:assign` |
| POST | `/corrective-actions/{id}/update-progress` | mettre à jour l'avancement | `corrective_action:update_progress` |
| POST | `/corrective-actions/{id}/verify` | vérifier l'efficacité | `corrective_action:verify` |
| POST | `/corrective-actions/{id}/close` | clôturer avec preuve/commentaire | `corrective_action:close` |
| POST | `/corrective-actions/{id}/cancel` | annuler avec motif | `corrective_action:close` |
| POST | `/field-missions` | créer une mission terrain | `field_mission:create` |
| GET | `/projects/{projectId}/field-missions` | lister les missions d'un projet | `field_mission:read` |
| GET | `/field-missions/{missionId}` | détail mission | `field_mission:read` |
| PATCH | `/field-missions/{missionId}` | modifier une mission | `field_mission:update` |
| POST | `/field-missions/{missionId}/status` | faire évoluer le statut | `field_mission:update` |
| POST | `/field-missions/{missionId}/validate` | valider une mission terminée | `field_mission:validate` |

## 5. Modèle de données

- `project_activities` : `zone_id`, `actual_start_date`, `actual_end_date`, `evidence_document_ids` (JSONB), `blocked`, `blocked_reason` (V57).
- `activity_progress` : quantité, unité, date, commentaire, preuves, statut workflow, version corrective, `submitted_at`, `decision_comment` (V57).
- `corrective_actions` : motif, cause, description, responsable, échéance, priorité, statut, avancement, preuves, `recommendation_id`, vérification, clôture (V57).
- `corrective_action_updates` : historique append-only typé (`CREATED/UPDATED/ASSIGNED/PROGRESS/VERIFIED/CLOSED/CANCELLED`) + preuves (V57).
- `field_missions` : zone, responsable, équipe (JSONB), programme, constats, preuves, dates réelles, validation (V57).

## 6. Décisions (validées)

| ID | Décision | Statut |
|---|---|---|
| M5-V01 | Alignement statuts activité M1 via migration additive + compatibilité | VALIDÉ |
| M5-V02 | Taux exécution sur quantités validées/planifiées ; pondération par `weight` | VALIDÉ |
| M5-V03 | `DRAFT → SUBMITTED → VALIDATED/REJECTED` ; `VALIDATED` immuable, version corrective | VALIDÉ |
| M5-V04 | `risk_id` et `recommendation_id` en références souples contrôlées projet/organisation | VALIDÉ |
| M5-V05 | Preuves `evidence_document_ids` JSONB (M10 non généralisé) | VALIDÉ |

## 7. Lots

- M5-E0 : cadrage + ADR-0019 + SUIVI.
- M5-E1 : migrations/entités/repos/permissions.
- M5-E2 : API progress + validation + timeline/overdue/execution/variance.
- M5-E3 : API corrective actions + workflow + historique.
- M5-E4 : tests intégration, recette, OpenAPI baseline.
- **M5-FINAL** : V57, enrichissement activité/missions, workflow complet, RBAC, tests étendus, documentation.

## 8. Risques et écarts assumés

- Quantités/unités non normalisées : le taux est calculé sans conversion d'unité ; une unité incohérente est refusée lorsque détectée.
- Références M9/M7/M10 souples : pas de FK dure, contrôle applicatif d'appartenance.
- Pondération avancée par unité et export de rapport M5 non implémentés.
- Les preuves restent des identifiants de documents ; le contrôle d'existence M10 n'est pas systématique.
