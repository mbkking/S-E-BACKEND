<!-- Recette et inventaire M8 Beneficiaires, menages et interventions. -->
# Recette M8 — Bénéficiaires, ménages et interventions

## Références
- Catalogue API §9 p.29-31
- Branche : `m8-beneficiaires-menages-interventions`
- Cadrage : `docs/cadrage/M8_BENEFICIAIRES_MENAGES_INTERVENTIONS_CADRAGE.md`
- ADR : `docs/adr/ADR-0022-modele-m8-beneficiaires-menages-interventions.md`

## Vérification
- `.\mvnw.cmd -DskipTests compile` : BUILD SUCCESS
- `.\mvnw.cmd "-Dtest=BeneficiaryIntegrationTest" test` : 1/1 PASS (Docker/Testcontainers)

## Endpoints couverts (MVP)
- Beneficiaires : GET/POST `/beneficiaries`, GET/PATCH `/beneficiaries/{id}`, POST `/beneficiaries/duplicate-check`, GET `/beneficiaries/{id}/history`, POST `/beneficiaries/{id}/projects`
- Ménages : GET/POST `/households`, GET/PATCH `/households/{id}`, POST `/households/{id}/members`, DELETE `/households/{id}/members/{memberId}`, GET `/households/{id}/history`
- Interventions : POST/GET `/interventions`, GET/PATCH `/interventions/{id}`, POST `/interventions/{id}/validate`
- Doublons/stats : GET `/beneficiaries/duplicates`, POST `/beneficiaries/duplicates/{caseId}/resolve`, GET `/beneficiaries/statistics/unique`

## Arbitrages appliqués
- M8-V01 : permissions nominatives dédiées, audit lecture nominative.
- M8-V02 : individus/ménages séparés, membres historisés.
- M8-V03 : direct/indirect sur inscription projet et intervention.
- M8-V04 : duplicate-check heuristique simple ; résolution auditée ; pas de fusion auto complète.
- M8-V05 : workflow intervention MVP `DRAFT/SUBMITTED/VALIDATED/REJECTED`; preuves UUID souples JSONB ; comptage DISTINCT.
- M8-V06 : périmètre projet + permissions.

## Résidus
- Fusion contrôlée complète (conservation/merge d'historiques) à approfondir.
- Détection doublons avancée/scoring riche et génération systématique de cas.
- Masquage nominatif fin par rôle/champ hors endpoint nominatif à renforcer.
- OpenAPI N-09 détaillé, tests négatifs RBAC/scope, Postman M8.
