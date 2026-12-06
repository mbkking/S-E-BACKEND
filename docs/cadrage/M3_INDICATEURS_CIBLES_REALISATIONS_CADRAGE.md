<!-- Document M3_INDICATEURS_CIBLES_REALISATIONS_CADRAGE.md : cadrage du Module 3 Indicateurs, cibles et realisations. -->
# Cadrage — Module 3 (M3) Indicateurs, cibles et réalisations

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M3 — Indicateurs, cibles et réalisations |
| Branche | `main` (lot M3-FINAL) |
| Statut | TERMINÉ (2026-12-06) |
| Date | 2026-12-06 (cadrage initial 2026-12-02) |
| Sources | `Catalogue_API.pdf` §4 p.14-16 ; `Cahier_des_charges.pdf` BF-M3-01..06, RG-07..12, RG-21, RG-22 ; ADR-0017 |
| Dépendances | M1 TERMINÉ (projets), M2 TERMINÉ (liens résultats logframe) |
| Migration | `V55__finalize_m3_indicators_targets_realisations.sql` (additive, V20/V21 conservées) |

## 2. Objectif

Gérer le cycle de vie complet d'un indicateur : référentiel (métadonnées, unité, sens, méthode de calcul, source, moyen de vérification, responsable, statut), valeurs de référence, cibles périodiques et désagrégées, réalisations soumises/validées/rejetées/corrigées, calculs d'atteinte directionnels, agrégations et statistiques, historique et liens avec les résultats du cadre logique M2.

## 3. Règles métier

| Réf. | Règle | Implémentation |
|---|---|---|
| BF-M3-01 | Indicateur : code, intitulé, définition, niveau, type, unité, source | `Indicator` + `IndicatorView` |
| BF-M3-02 | Baseline, date de référence, fréquence, sens, méthode de calcul, moyen de vérification, responsable | champs `Indicator` |
| BF-M3-03 | Cibles globales et périodiques, par désagrégation et projet | `IndicatorTarget` (période + désagrégation) |
| BF-M3-04 | Désagrégations (sexe, âge, région, handicap…) | `IndicatorDisaggregation` (dimension + valeurs JSON) |
| BF-M3-05 | Réalisations validées et version de calcul | `IndicatorRealisation` + workflow + `calculationVersion` |
| BF-M3-06 | Atteinte = réalisation validée de la période / cible de la même période × 100 | moteur `IndicatorService` |
| RG-07 | Sens `INCREASE` / `DECREASE` explicite | `IndicatorDirection` |
| RG-08 | Les périodes de cibles de même granularité et même désagrégation ne se chevauchent pas | `ensureNoTargetOverlap` (409) |
| RG-09 | Cible nulle ou absente => `N/A`, jamais de division par zéro | `achievementRate` |
| RG-10 | Agrégation cohérente : même projet, unité, sens et méthode | `aggregateStatistics` (400 sinon) |
| RG-11 | Périodes de réalisation cohérentes et non chevauchantes par zone/désagrégation | `validatePeriod`, `ensureNoRealisationOverlap` |
| RG-12 | Indicateur inversé : formule directionnelle, pas le ratio simple | `DECREASE = cible / réalisé × 100` |
| RG-21 | Séparation des tâches : le déclarant ne valide/rejette pas sa réalisation | `ensureNotSubmitter` (409) |
| RG-22 | Seules les réalisations `VALIDATED` comptent ; saisie manuelle autorisée et auditée | filtres + `AuditService` |

## 4. Calculs

- **Taux d'atteinte** : `INCREASE = réalisé / cible × 100` ; `DECREASE = cible / réalisé × 100`. Cible nulle/absente => `N/A`. En `DECREASE`, réalisé nul ou négatif => 100 % (aucune division par zéro).
- **Écart à la cible** : `réalisé - cible`.
- **Progression** : `(réalisé - baseline) / (cible - baseline) × 100` en `INCREASE` ; `(baseline - réalisé) / (baseline - cible) × 100` en `DECREASE`. Dénominateur nul => `null`.
- **Agrégation** des réalisations validées : `SUM_VALIDATED` (défaut), `AVERAGE_VALIDATED`, `LAST_VALIDATED`, `COUNT_VALIDATED`, `MIN_VALIDATED`, `MAX_VALIDATED`.
- **Périodes** : une réalisation contribue à une période si ses bornes chevauchent la période demandée ; les cibles sont recherchées par correspondance exacte puis par chevauchement.
- **Désagrégation** : filtres optionnels `disaggregationId` + `disaggregationValue` sur performance, recalcul, statistiques et cibles.
- **Agrégation multi-indicateurs** : refusée si projets, unités, directions ou méthodes diffèrent ; cible agrégée `null` si une cible manque.

## 5. Workflow des réalisations

`SUBMITTED` (création) → `VALIDATED` ou `REJECTED` (par un validateur distinct du déclarant, RG-21) → correction `PATCH` hors `VALIDATED` (retour `SUBMITTED`). Une réalisation `VALIDATED` est immuable (409). Seules les `VALIDATED` alimentent les calculs officiels. Toutes les transitions sont historisées dans `indicator_history`.

## 6. API (25 endpoints M3 + liens M2)

| Méthode | Endpoint | Fonction | Permission |
|---:|---|---|---|
| GET | `/indicators` | catalogue (q, level, projectId, unit, type, status, managerId, pagination) | `indicator:read` |
| GET | `/indicators/statistics` | agrégat de plusieurs indicateurs homogènes | `indicator:read` |
| POST | `/indicators` | créer un indicateur | `indicator:create` |
| GET | `/indicators/{id}` | fiche détaillée | `indicator:read` |
| PATCH | `/indicators/{id}` | modifier métadonnées / statut / formule (version) | `indicator:update` |
| GET | `/indicators/{id}/targets` | cibles par période | `indicator:read` |
| POST | `/indicators/{id}/targets` | créer une cible | `indicator:manage_targets` |
| GET | `/indicators/{id}/disaggregations` | lister les désagrégations | `indicator:read` |
| POST | `/indicators/{id}/disaggregations` | ajouter une désagrégation | `indicator:manage_disaggregations` |
| PATCH | `/indicators/{id}/disaggregations/{did}` | modifier une désagrégation | `indicator:manage_disaggregations` |
| DELETE | `/indicators/{id}/disaggregations/{did}` | supprimer une désagrégation non utilisée | `indicator:manage_disaggregations` |
| POST | `/indicators/{id}/realisations` | saisir une réalisation | `indicator:create_realisation` |
| GET | `/indicators/{id}/realisations` | lister (statut, période, zone, source) | `indicator:read` |
| POST | `/indicators/{id}/recalculate` | recalculer (période + désagrégation) | `indicator:recalculate` |
| GET | `/indicators/{id}/performance` | atteinte, écart, progression, baseline | `indicator:read` |
| GET | `/indicators/{id}/statistics` | global, par période, par désagrégation | `indicator:read` |
| GET | `/indicators/{id}/history` | historique append-only | `indicator:read` |
| GET | `/indicators/{id}/results` | résultats M2 liés | `indicator:read` |
| GET | `/indicators/{id}/export` | export JSON | `indicator:export` |
| GET | `/realisations/{id}` | détail / provenance | `indicator:read` |
| PATCH | `/realisations/{id}` | corriger une réalisation non validée | `indicator:create_realisation` |
| POST | `/realisations/{id}/validate` | valider | `indicator:validate_realisation` |
| POST | `/realisations/{id}/reject` | rejeter avec motif | `indicator:validate_realisation` |
| PATCH | `/targets/{id}` | corriger une cible | `indicator:manage_targets` |
| DELETE | `/targets/{id}` | désactiver une cible | `indicator:manage_targets` |

Association à un résultat : `POST /results/{resultId}/indicators` et `DELETE /results/{resultId}/indicators/{indicatorId}` (M2) ; lecture inverse via `GET /indicators/{id}/results`.

## 7. Modèle

- `indicators` : `project_id`, `code`, `title`, `definition`, `indicator_type`, `level`, `unit`, `baseline`, `baseline_date`, `frequency`, `direction`, `calculation_method`, `calculation_version`, `source`, `means_of_verification`, `manager_id`, `status` (`ACTIVE/INACTIVE/ARCHIVED`), `active`, `version`.
- `indicator_targets` : `indicator_id`, `period_type`, `period_start`, `period_end`, `target_value`, `disaggregation_id`, `disaggregation_value`, `active`, `version`.
- `indicator_disaggregations` : `indicator_id`, `dimension`, `values_json`.
- `indicator_realisations` : `indicator_id`, période, `value`, `status`, `source`, `justification`, `manual`, `zone_label`, désagrégation, déclarant/validateur, dates de soumission/validation/rejet, motif.
- `indicator_history` : append-only (`action`, acteur, cible/réalisation, détails, date).

## 8. Permissions

`indicator:read/create/update/manage_targets/manage_disaggregations/create_realisation/validate_realisation/recalculate/export`. ADMIN reste strictement technique (V52) ; SE porte tous les droits M3 ; CP/COORD/DIR disposent de `read`, `manage_targets`, `export` et, depuis V55, `validate_realisation`.

## 9. Décisions finales

| ID | Décision |
|---|---|
| M3-V01 | Méthodes d'agrégation `SUM/AVERAGE/LAST/COUNT/MIN/MAX_VALIDATED` ; `calculationVersion` incrémentée si sens ou méthode change. |
| M3-V02 | Chevauchement de cibles interdit à granularité + désagrégation identiques (409) ; périodes différentes conservées sans écrasement. |
| M3-V03 | Export JSON livré ; CSV/XLSX/PDF renvoient 400 explicite (hors périmètre). |
| M3-V04 | Saisie manuelle autorisée et auditée ; workflow `SUBMITTED → VALIDATED/REJECTED`, correction hors `VALIDATED`. |
| M3-V05 | Taux d'atteinte directionnel (`INCREASE`/`DECREASE`), progression depuis baseline, garde-fous division par zéro. |

## 10. Lots

| Lot | Statut | Contenu |
|---|---|---|
| M3-E0 | TERMINÉ | Cadrage + ADR-0017. |
| M3-E1 | TERMINÉ | V20/V21 : tables et permissions M3. |
| M3-E2 | TERMINÉ | API CRUD, cibles, désagrégations, réalisations, performance, historique. |
| M3-E3 | TERMINÉ | Recette initiale. |
| M3-AUDIT | TERMINÉ | Audit sécurité/périmètre, 266 tests. |
| M3-FINAL | TERMINÉ | V55 : métadonnées enrichies, cibles désagrégées, workflow complet, correction, calculs directionnels, statistiques, agrégats, liens résultats, 328 tests. |
