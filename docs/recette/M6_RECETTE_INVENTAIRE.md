<!-- Document M6_RECETTE_INVENTAIRE.md : inventaire recette du Module 6 Tableaux de bord et analyses. -->
# Recette — Module 6 (M6) Tableaux de bord et analyses

## Métadonnées
- Module : M6 — Tableaux de bord et analyses
- Branche : `m6-tableaux-de-bord-analyses`
- Statut : TESTÉ (MVP)
- Date : 2026-12-04
- Source : Catalogue API §7 p.24-25

## Livré
- V26 : table `dashboard_export_jobs`.
- V27 : permissions `dashboard:*` et mapping rôles.
- Endpoints dashboards : portfolio, project, indicators, activities, geography, trends.
- Endpoints dépendances non livrées : beneficiaries/risks/budget retournent `sourceStatus=NOT_AVAILABLE` (M6-V01).
- Exports MVP : `POST /dashboards/export` (CSV/JSON), `GET /dashboards/exports/{jobId}`, `GET /dashboards/exports/{jobId}/download`.
- Contrôle d’accès : `@PreAuthorize` dashboard:* + `ScopeGuard` sur projets.

## Vérification
- `.\\mvnw.cmd -DskipTests compile` : BUILD SUCCESS.
- `.\\mvnw.cmd "-Dtest=DashboardIntegrationTest" test` : 1/1 PASS (Docker/Testcontainers).

## Résidus
- M7/M8/M9 non livrés : budget/bénéficiaires/risques en `NOT_AVAILABLE`.
- Export PDF/XLSX non implémenté (MVP CSV/JSON).
- Pas de snapshot persistant/perf avancée (M6-V02).
- OpenAPI N-09 détaillé M6 restant.
- Tests négatifs RBAC/périmètre M6 à compléter.
