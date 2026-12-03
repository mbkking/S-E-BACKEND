<!-- Document M5_SUIVI_EXECUTION_ACTIONS_CORRECTIVES_CADRAGE.md : cadrage du Module 5 Suivi de l'exécution et actions correctives. -->
# Cadrage — Module 5 (M5) Suivi de l'exécution et actions correctives

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M5 — Suivi de l'exécution et actions correctives |
| Branche | `m5-suivi-execution-actions-correctives` |
| Statut | EN_COURS (E0 cadrage) |
| Date | 2026-12-03 |
| Sources | `Catalogue_API.pdf` §6 p.812-919 ; dépendances M1 (project_activities), M3 (indicateurs, distinction taux), M9 (risques, lien optionnel) |
| Dépendances | M1 TESTÉ (activités/projet), M3 TESTÉ (indicateurs/taux atteinte) |

## 2. Objectif (SOURCE Catalogue §6)

Comparer planification, réalisations et échéances par activité ; suivre statuts et avancement physique ; détecter retards/écarts ; gérer les plans correctifs.

## 3. Règles métier (SOURCE Catalogue §6)

| Réf. | Règle | Cible implémentation |
|---|---|---|
| M5-R1 | Statuts activité : `PLANIFIEE, AFFECTEE, EN_COURS, EN_RETARD, ACHEVEE, ANNULEE` | À VALIDER M5-V01 (alignement avec `project_activities.status` M1 actuel `PLANNED`) |
| M5-R2 | Taux d'exécution = quantité réalisée / quantité planifiée × 100 si quantités comparables | calcul service, unité cohérente |
| M5-R3 | Si quantités non comparables, méthode d'avancement pondéré documentée et versionnée | À VALIDER M5-V02 (MVP : avancement manuel %) |
| M5-R4 | Taux d'atteinte indicateur ≠ taux d'exécution physique activité/projet | séparation API/calculs, pas de confusion |
| M5-R5 | Plan correctif : motif, action, responsable, échéance, statut, lien vers activité/risque | entité corrective_action |
| M5-R6 | Correction brouillon/non validé possible ; sinon version corrective | À VALIDER M5-V03 |
| M5-R7 | Validation avancement terrain par SUP/CHEF DE PROJET habilité | workflow progress |

## 4. Endpoints Catalogue §6 (cible)

| Méthode | Endpoint | Fonction | Droits indicatifs |
|---:|---|---|---|
| GET | /projects/{projectId}/execution | synthèse exécution, filtres période/zone | CHEF_PROJET/COORD/SE |
| GET | /activities/{activityId}/progress | historique avancement et pièces | Périmètre projet |
| POST | /activities/{activityId}/progress | quantité, unité, date, commentaire, preuves | CHEF_PROJET/SUP/AGENT affecté |
| PATCH | /progress/{progressId} | corriger brouillon/non validé ; sinon version corrective | Droit spécifique |
| POST | /progress/{progressId}/validate | valider avancement terrain | SUP/CHEF_PROJET habilité |
| GET | /activities/{activityId}/timeline | jalons, dates prévues/réelles, retards | Périmètre projet |
| GET | /activities/overdue | retards par projet, zone, responsable | CHEF_PROJET/COORD |
| POST | /corrective-actions | créer action corrective | CHEF_PROJET |
| GET | /corrective-actions | filtres projectId/status/ownerId/dueBefore | CHEF_PROJET/COORD/SE |
| GET | /corrective-actions/{id} | détail et historique | Périmètre projet |
| PATCH | /corrective-actions/{id} | modifier plan avant clôture | CHEF_PROJET |
| POST | /corrective-actions/{id}/assign | affecter responsable | CHEF_PROJET |
| POST | /corrective-actions/{id}/update-progress | mettre à jour avancement | Responsable affecté |
| POST | /corrective-actions/{id}/close | clôturer avec preuve et commentaire | CHEF_PROJET/validateur |
| GET | /projects/{projectId}/execution/variance | écarts planning/réalisation | CHEF_PROJET/COORD/DIR |

## 5. Modèle de données cible (brouillon, À VALIDER)

- `activity_progress` : id, activity_id, quantity_completed, unit, reported_at, comment, status (DRAFT/SUBMITTED/VALIDATED/REJECTED), reported_by, validated_by, validated_at, evidence_document_ids (JSONB ou table lien), version/corrective_of.
- `corrective_actions` : id, project_id, activity_id nullable, risk_id nullable (UUID soft ref M9), reason, action_description, owner_id, due_date, priority, status, closed_at, close_comment, evidence.
- `corrective_action_updates` / historique : append-only updates.
- Extension `project_activities` : alignement statuts M5 (À VALIDER) ; pas de casse destructive.

## 6. Décisions initiales (À VALIDER)

| ID | Défaut proposé | Statut |
|---|---|---|
| M5-V01 | Aligner statuts activité M1 (`PLANNED`) vers M5 (`PLANIFIEE`...) via migration additive + mapping compatibilité ; conserver lecture anciens statuts | À VALIDER |
| M5-V02 | MVP : taux exécution basé sur quantité activité M1 ; si quantité absente, avancement manuel 0-100 requis | À VALIDER |
| M5-V03 | Progression : DRAFT modifiable, SUBMITTED validable/rejetable, VALIDATED immuable -> version corrective | À VALIDER |
| M5-V04 | Lien risque `riskId` UUID optionnel sans FK dure (M9 non livré) | À VALIDER |
| M5-V05 | Preuves : liste `evidenceDocumentIds` UUID/JSONB MVP (M10 documents non livré) | À VALIDER |

## 7. Lots

- M5-E0 : cadrage + ADR-0019 + SUIVI.
- M5-E1 : migrations/entités/repos/permissions (progress, corrective actions, statuts activité).
- M5-E2 : API progress + validation + timeline/overdue/execution/variance.
- M5-E3 : API corrective actions + workflow + historique.
- M5-E4 : tests intégration, recette, OpenAPI baseline.

## 8. Risques

- Alignement statut activité M1/M5 : risque régression si migration non additive.
- Quantités/units non normalisées : calcul taux peut être ambigu.
- Liens M9/M10 absents : références souples nécessaires.
