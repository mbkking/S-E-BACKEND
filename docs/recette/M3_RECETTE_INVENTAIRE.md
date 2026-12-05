<!-- Document M3_RECETTE_INVENTAIRE.md : inventaire recette du Module 3 Indicateurs, cibles et realisations. -->
# Recette — Module 3 (M3) Indicateurs, cibles et réalisations

## Métadonnées
- Module : M3 — Indicateurs, cibles et réalisations
- Branche : `m3-indicateurs-cibles-realisations`
- Statut : TESTÉ (audit M3-AUDIT 2026-12-05 : `mvnw verify` vert, 266 tests)
- Date : 2026-12-05 (livraison initiale 2026-12-02 ; audit 2026-12-05)
- Sources : Catalogue API §4 p.14-16 ; CDC BF-M3-01..06, RG-07..12, RG-22

## Livré
- V20/V21 : tables indicateurs/cibles/désagrégations/réalisations + permissions `indicator:*` (aucune migration nouvelle en audit).
- API : 19 endpoints — CRUD indicateurs, cibles (create/update/deactivate, contrôle chevauchement), désagrégations, réalisations (saisie, validate, reject), performance, history, recalculate, export json.
- Sécurité : `@PreAuthorize` par permission (9 `indicator:*` seedées V21), périmètre projet via `ScopeGuard.requireProject`, audit sur actions clés.

## Vérification
- `.\mvnw.cmd -B verify` : BUILD SUCCESS, **266 tests**, 0 échec (2026-12-05).
- `IndicatorIntegrationTest` : **6/6 PASS** ; `ProjectIntegrationTest` : **9/9 PASS** (dont le test transverse M1-A7).

## Couverture tests (audit M3-AUDIT)

| Test | Couverture |
|---|---|
| `indicatorLifecycle` | create/get/list/patch, cibles (chevauchement 409), désagrégation, réalisation, validate, performance (taux 80 %), history, export json (200) et pdf (400). |
| `indicatorListRequiresPermission` | 403 sur `GET /indicators` sans permission. |
| `uncoveredM3EndpointsNominalCoverage` | 7 endpoints non testés : GET désagrégations, GET réalisations, GET réalisation détail, POST recalculate (CALCULATED, taux 80), PATCH cible, DELETE cible (désactivation `active=false`), POST reject (400 sans motif puis REJECTED avec motif). |
| `indicatorEndpointsRejectUserWithoutPermission` | 403 isolés (même organisation, aucun rôle) sur **19 opérations** M3 + 401 sans jeton. |
| `indicatorOnForeignOrganizationReturnsNotFound` | 404 périmètre (admin d'une autre organisation) sur **19 opérations** + liste vide (200) pour l'organisation étrangère. |
| `projectScopedAssignmentIsolatesIndicatorPerimeter` | Périmètre projet : affectation limitée à un projet → liste filtrée sur ce projet, 404 sur accès directs (détail, filtre `projectId`, création, réalisation), accès au projet d'affectation préservé. |

## Anomalies corrigées (audit M3-AUDIT, 2026-12-05)
- **M3-A1 (sécurité)** : `GET /api/v1/indicators` (sans `projectId`) exposait tous les indicateurs de l'organisation aux utilisateurs à affectation limitée à un projet, alors que les accès directs renvoient 404 (`ScopeGuard.requireProject`) — fuite de métadonnées inter-projets, même classe que M1-A1. → `IndicatorService.list` filtre désormais sur les projets accessibles (affectation projet vs organisation), aligné sur `DashboardService`/`ExecutionService`.
- **M1-A7 (correction transverse détectée sur M3)** : `GET /api/v1/projects` présentait le même écart → `ProjectService.list` aligné ; test `ProjectIntegrationTest.projectListHonorsProjectScopedAssignment`.
- **M3-A2 (documentation)** : `indicator:manage` et `target:manage` référencés dans le tableau indicatif M0 §3.3 alors qu'aucune seed ne les utilise → note d'alignement étendue (réel : 9 permissions `indicator:*` en V21).
- **M3-A3 (recette)** : compteur réel 6/6 ; résidu « scope cross-project à ajouter » levé (couvert par `projectScopedAssignmentIsolatesIndicatorPerimeter`).

## Résidus / arbitrages à confirmer
- M3-V01 : calcul performance SUM_VALIDATED simple ; versioning formule avancé non implémenté.
- M3-V02 : chevauchement cibles rejeté pour même granularité/période active (409).
- M3-V03 : export `json` implémenté ; `csv/xlsx/pdf` renvoient 400 explicite dans ce lot.
- M3-V04 : saisie manuelle réalisation autorisée, statut SUBMITTED puis VALIDATED/REJECTED, auditée.
- **RG-12 (décision ouverte, non bloquante)** : la direction `DECREASE` est stockée sur l'indicateur mais le taux d'atteinte reste un ratio simple réalisation validée/cible×100 — `calculationMethod`/`direction` ne sont pas appliqués au calcul. Formule exacte à valider avant implémentation.
- Workflow réalisation : aucun garde-fou d'état (reject d'une réalisation déjà VALIDATED accepté) — comportement actuel documenté, à confirmer.
- `zoneLabel` : étiquette libre ; `ScopeGuard.requireZone` jamais appelé en M3 (aucune règle M3 n'impose de périmètre zone sur les indicateurs — constat, non bloquant).
- `POST /imports/indicators` (endpoint M11) : stub — en-tête validé puis lignes acceptées sans écriture d'indicateur (`processImportRow` default) — à implémenter ou confirmer hors périmètre.
- Partages de projet (M0) : la lecture détail d'un indicateur accepte le partage actif (`requireProject`), mais la liste des indicateurs ne reflète que les affectations — observation, inchangé en M3.
- N-09 : schémas OpenAPI détaillés M3 à compléter (contrat inchangé en audit : aucun endpoint/schéma modifié, régénération non requise).
