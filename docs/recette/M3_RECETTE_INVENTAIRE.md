<!-- Document M3_RECETTE_INVENTAIRE.md : inventaire recette du Module 3 Indicateurs, cibles et realisations. -->
# Recette — Module 3 (M3) Indicateurs, cibles et réalisations

## Métadonnées
- Module : M3 — Indicateurs, cibles et réalisations
- Branche : `m3-indicateurs-cibles-realisations`
- Statut : TESTÉ (tests ciblés PASS)
- Date : 2026-12-02
- Sources : Catalogue API §4 p.14-16 ; CDC BF-M3-01..06, RG-07..12, RG-22

## Livré
- V20/V21 : tables indicateurs/cibles/désagrégations/réalisations + permissions `indicator:*`.
- API : CRUD indicateurs, cibles (create/update/deactivate, contrôle chevauchement), désagrégations, réalisations (saisie, validate, reject), performance, history, recalculate, export json.
- Sécurité : `@PreAuthorize` par permission, périmètre projet via `ScopeGuard`, audit sur actions clés.

## Vérification
- `.\mvnw.cmd -DskipTests compile` : BUILD SUCCESS.
- `.\mvnw.cmd "-Dtest=IndicatorIntegrationTest" test` : 1/1 PASS (Docker/Testcontainers).

## Résidus / arbitrages à confirmer
- M3-V01 : calcul performance SUM_VALIDATED simple ; versioning formule avancé non implémenté.
- M3-V02 : chevauchement cibles rejeté pour même granularité/période active (409).
- M3-V03 : export `json` implémenté ; `csv/xlsx/pdf` renvoient 400 explicite dans ce lot.
- M3-V04 : saisie manuelle réalisation autorisée, statut SUBMITTED puis VALIDATED/REJECTED, auditée.
- N-09 : schémas OpenAPI détaillés M3 à compléter.
- Tests négatifs/périmètre/règles métier supplémentaires à ajouter (DECREASE formule paramétrée, RBAC fine, scope cross-project).
