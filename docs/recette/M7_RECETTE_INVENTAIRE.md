<!-- Recette et inventaire M7 Evaluations et recommandations. -->
# Recette M7 — Évaluations et recommandations

## Références
- Catalogue API §8 p.26-28
- Branche : `m7-evaluations-recommandations`
- Cadrage : `docs/cadrage/M7_EVALUATIONS_RECOMMANDATIONS_CADRAGE.md`
- ADR : `docs/adr/ADR-0021-modele-m7-evaluations-recommandations.md`

## Vérification
- `.\mvnw.cmd -DskipTests compile` : BUILD SUCCESS
- `.\mvnw.cmd "-Dtest=EvaluationIntegrationTest" test` : 1/1 PASS (Docker/Testcontainers)

## Endpoints couverts (MVP)
- GET/POST `/evaluations`, GET/PATCH `/evaluations/{id}`
- POST/GET `/evaluations/{id}/criteria`, PATCH `/evaluation-criteria/{id}`
- POST `/evaluations/{id}/questions`, `/methods`, `/findings`
- POST `/findings/{id}/evidence`
- POST/GET `/evaluations/{id}/recommendations`
- GET/PATCH `/recommendations/{id}`, POST `/recommendations/{id}/assign|progress|verify`
- POST `/evaluations/{id}/submit|approve|publish`
- GET `/evaluations/{id}/export` (MVP JSON/CSV ; PDF/Word différé M7-V04)

## Arbitrages appliqués
- M7-V01 : workflow `PLANNED -> DRAFT/SUBMITTED -> APPROVED -> PUBLISHED`
- M7-V02 : preuves UUID souples (documentId) sans FK M10
- M7-V03 : recommandations `OPEN/IN_PROGRESS/IMPLEMENTED/VERIFIED/CANCELLED`
- M7-V04 : export MVP JSON/CSV
- M7-V05 : critères OCDE-CAD contrôlés

## Résidus
- Export PDF/Word/gabarits non implémenté.
- Lien preuve-document non validé contre M10 (UUID souple).
- Tests négatifs RBAC/workflow/scope à renforcer.
- OpenAPI N-09 détaillé à compléter.
- Postman M7 non ajouté.
