<!-- Document M3_RECETTE_INVENTAIRE.md : inventaire recette du Module 3 Indicateurs, cibles et realisations. -->
# Recette — Module 3 (M3) Indicateurs, cibles et réalisations

## Métadonnées
- Module : M3 — Indicateurs, cibles et réalisations
- Branche : `main` (lot M3-FINAL)
- Statut : **TERMINÉ** (2026-12-06)
- Date : 2026-12-06 (livraison initiale 2026-12-02 ; audit 2026-12-05 ; finalisation 2026-12-06)
- Sources : Catalogue API §4 p.14-16 ; CDC BF-M3-01..06, RG-07..12, RG-21, RG-22 ; ADR-0017
- Migration : **V55** `V55__finalize_m3_indicators_targets_realisations.sql` (additive, V20/V21 conservées)

## Livré

### Modèle et migration
- `indicators` enrichi : `indicator_type`, `means_of_verification`, `manager_id`, `status` (`ACTIVE/INACTIVE/ARCHIVED`), `baseline_date`, `calculation_version`.
- `indicator_targets` : désagrégation (`disaggregation_id`, `disaggregation_value`) ; cibles multi-périodes conservées.
- `indicator_realisations` : `justification`, désagrégation, `submitted_at`/`validated_at`/`rejected_at`.
- `indicator_history` : historique append-only.
- Index et contraintes (statut, version de calcul, FK désagrégation, manager).
- Permissions `indicator:validate_realisation` étendues à `CP`, `COORD`, `DIR` (SE déjà couvert).

### API (25 endpoints M3 + liens M2)
- Catalogue et fiche : `GET /indicators` (filtres `q`, `level`, `projectId`, `unit`, `type`, `status`, `managerId`), `GET /indicators/{id}`, `POST /indicators`, `PATCH /indicators/{id}`.
- Cibles : `GET/POST /indicators/{id}/targets`, `PATCH/DELETE /targets/{id}` (chevauchement 409, désactivation).
- Désagrégations : `GET/POST /indicators/{id}/disaggregations`, `PATCH/DELETE /indicators/{id}/disaggregations/{did}` (suppression refusée si utilisée).
- Réalisations : `POST/GET /indicators/{id}/realisations`, `GET/PATCH /realisations/{id}`, `POST /realisations/{id}/validate`, `POST /realisations/{id}/reject`.
- Calculs et analyse : `GET /indicators/{id}/performance`, `POST /indicators/{id}/recalculate`, `GET /indicators/{id}/statistics`, `GET /indicators/statistics`, `GET /indicators/{id}/history`, `GET /indicators/{id}/results`, `GET /indicators/{id}/export`.
- Association M2 : `POST/DELETE /results/{resultId}/indicators[/{indicatorId}]`.

### Sécurité
- `@PreAuthorize` par permission `indicator:*` (9 permissions V21, validation étendue V55).
- Périmètre projet via `ScopeGuard.requireProject` sur toutes les opérations sur ressource ; listes filtrées par affectations projet/organisation.
- Séparation des tâches RG-21 : déclarant ≠ validateur (409).
- Audit des actions clés et historique métier append-only.

## Vérification

| Vérification | Résultat |
|---|---|
| `.\mvnw.cmd -B verify` | `BUILD SUCCESS`, **328 tests**, 0 échec, 0 erreur (2026-12-06). |
| `IndicatorIntegrationTest` | **15/15 PASS**. |
| `FlywayMigrationIntegrationTest` | **3/3 PASS** (V55). |
| `SeBackendApplicationTests` | **3/3 PASS** (V55). |
| OpenAPI | Régénéré depuis `/v3/api-docs` : **281 paths, 418 schémas**. |

## Couverture tests (`IndicatorIntegrationTest`, 15 tests)

| Test | Couverture |
|---|---|
| `indicatorLifecycle` | Création complète (type, moyen de vérification, responsable, baseline datée, statut), get/list filtrée, PATCH + version de calcul, cibles 2027/2028 sans écrasement, chevauchement 409, désagrégation create/update, réalisation + correction, auto-validation 409 (RG-21), validation par un second utilisateur, immutabilité 409, performance INCREASE 85 %, statistiques, résultats liés, historique (9 actions), export JSON/PDF. |
| `decreaseIndicatorUsesInverseAchievementRateAndProgression` | Indicateur inversé : taux `cible/réalisé×100` = 80 %, écart, progression 93,75 %, non favorable. |
| `zeroOrMissingTargetReturnsNotApplicableWithoutDivisionByZero` | Cible nulle => taux `null`, statut `N/A`, aucune division par zéro. |
| `performanceWithoutTargetOrRealisationIsNotApplicable` | Aucune cible/réalisation => `N/A`. |
| `nullAndInvalidValuesAreRejected` | Unité absente, valeur de cible/réalisation nulle, période absente ou inversée, méthode inconnue, statut inconnu => 400. |
| `multipleTargetsArePreservedPerPeriodAndDisaggregation` | Cibles 2027/2028 + désagrégées H/F ; chevauchement même désagrégation 409 ; 4 cibles conservées. |
| `realisationsOverlapIsRejectedExceptAcrossDisaggregation` | Chevauchement de réalisation 409, sauf désagrégation différente. |
| `rejectionRequiresReasonAndAllowsCorrection` | Rejet sans motif 400, rejet motivé, correction après rejet => `SUBMITTED`, auto-rejet 409. |
| `validateRequiresSubmittedStatus` | Double validation et rejet après validation => 409. |
| `disaggregationStatisticsAndDeletionGuard` | Statistiques par désagrégation (H 83,33 %, F 75 %), suppression d'une désagrégation utilisée 409. |
| `aggregateStatisticsRequireHomogeneousIndicators` | Agrégat 2 indicateurs (120/200 = 60 %), unités incompatibles 400, projets différents 400. |
| `indicatorListRequiresPermission` | 403 sans permission. |
| `indicatorEndpointsRejectUserWithoutPermission` | 403 isolés sur les 25 opérations M3 + 401 sans jeton. |
| `indicatorOnForeignOrganizationReturnsNotFound` | 404 périmètre sur les 25 opérations + liste vide (200) pour une autre organisation. |
| `projectScopedAssignmentIsolatesIndicatorPerimeter` | Périmètre projet : liste filtrée, 404 sur accès directs, accès au projet d'affectation préservé. |

## Anomalies et décisions

- **M3-A1** (audit 2026-12-05) : fuite de métadonnées inter-projets sur `GET /indicators` sans `projectId` — corrigée par filtrage des projets accessibles (+ correction transverse M1-A7 sur `GET /projects`).
- **M3-A2** (audit) : couverture incomplète — corrigée puis étendue à 15 tests.
- **M3-A3/M3-A4** (audit) : documentation et recette alignées.
- **M3-FINAL** : direction `DECREASE` désormais appliquée au taux et à la progression ; garde-fous de workflow (validation/rejet depuis `SUBMITTED`, immutabilité `VALIDATED`) ; cibles multiples par désagrégation ; statistiques et agrégats ; historique enrichi ; liens résultats M2.

## Résidus assumés

- Export CSV/XLSX/PDF : renvoie 400 explicite ; seul `format=json` est livré (M3-V03).
- `POST /imports/indicators` (M11) reste un stub hors périmètre M3.
- `zoneLabel` des réalisations est une étiquette libre ; `ScopeGuard.requireZone` n'est pas appelé (aucune règle M3 ne l'exige).
- La liste des indicateurs reflète les affectations projet/organisation, pas les partages de projet M0 (observation commune, non bloquante).
