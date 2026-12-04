<!-- Recette et inventaire M9 Risques et mesures d'attenuation. -->
# Recette M9 — Risques et mesures d’atténuation

## Références
- Catalogue API §10 p.32-33
- Branche : `m9-risques-mesures-attenuation`
- Cadrage : `docs/cadrage/M9_RISQUES_MESURES_ATTENUATION_CADRAGE.md`
- ADR : `docs/adr/ADR-0023-modele-m9-risques-mesures-attenuation.md`

## Vérification
- `.\mvnw.cmd -DskipTests compile` : BUILD SUCCESS
- `.\mvnw.cmd "-Dtest=RiskIntegrationTest" test` : 1/1 PASS (Docker/Testcontainers)

## Endpoints couverts (MVP)
- GET/POST `/risks`, GET/PATCH `/risks/{id}`
- POST/GET `/risks/{id}/assessments`
- POST/GET `/risks/{id}/mitigations`, PATCH `/mitigations/{id}`, POST `/mitigations/{id}/progress`
- POST `/risks/{id}/link-corrective-action`, `/close`, `/reopen`
- GET `/risks/heatmap`

## Arbitrages appliqués
- M9-V01 : probabilité/impact 1-5, criticité P×I, seuils LOW/MEDIUM/HIGH/CRITICAL.
- M9-V02 : statuts `OPEN, UNDER_MONITORING, MITIGATED, CLOSED`.
- M9-V03 : liens optionnels activity/result/correctiveAction/residualRisk.
- M9-V04 : `risk_assessments` + audit.
- M9-V05 : mitigations `PLANNED, IN_PROGRESS, DONE, CANCELLED`, preuve UUID souple.
- M9-V06 : heatmap 5x5 par projectId.

## Résidus
- Seuils criticité configurables par organisation non implémentés.
- Liens résultat/risk résiduel non validés fonctionnellement par modules cibles.
- Tests négatifs RBAC/scope/workflow, OpenAPI N-09 détaillé, Postman M9.
