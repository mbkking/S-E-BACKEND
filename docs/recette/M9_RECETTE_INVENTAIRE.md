<!-- Recette et inventaire M9 Risques et mesures d’attenuation. -->
# Recette M9 — Risques et mesures d’atténuation

## Références
- Catalogue API §10 p.32-33
- Branche : `m9-risques-mesures-attenuation`
- Cadrage : `docs/cadrage/M9_RISQUES_MESURES_ATTENUATION_CADRAGE.md`
- ADR : `docs/adr/ADR-0023-modele-m9-risques-mesures-attenuation.md`

## Vérification
- `.\mvnw.cmd -DskipTests compile` : BUILD SUCCESS
- `.\mvnw.cmd "-Dtest=RiskIntegrationTest" test` : 7/7 PASS (Docker/Testcontainers)
- `.\mvnw.cmd verify` : BUILD SUCCESS (suite complète, 359 tests)

## Endpoints couverts (MVP finalisé)
- GET/POST `/risks`, GET/PATCH `/risks/{id}`
- GET `/risks/{id}/history`
- POST/GET `/risks/{id}/assessments`, GET/POST `/risks/{id}/residual`
- POST/GET `/risks/{id}/mitigations`, PATCH `/mitigations/{id}`, POST `/mitigations/{id}/progress`, POST `/mitigations/{id}/verify`
- POST `/risks/{id}/link-corrective-action`, `/close`, `/reopen`
- GET `/risks/heatmap`

## Scénarios de tests couverts
- Criticité fixe 1-5 (P×I, seuils LOW/MEDIUM/HIGH/CRITICAL) et calculs.
- Historique lifecycle (création, évaluation, changement de statut) via `risk_history`.
- Risque résiduel (évaluation RESIDUAL, alimentation probabilité/impact/criticité).
- Cycle mesure : PLANNED → IN_PROGRESS → DONE → vérification, puis risque MITIGATED, close, reopen.
- Transitions de statut contrôlées (OPEN→MITIGATED refus, CLOSE double refus).
- Heatmap 5×5 agrégée par probabilité×impact.
- RBAC (`risk:read` requis) et scope inter-organisations (404).

## Arbitrages appliqués
- M9-V01 : probabilité/impact 1-5, criticité P×I, seuils LOW/MEDIUM/HIGH/CRITICAL.
- M9-V02 : statuts `OPEN, UNDER_MONITORING, MITIGATED, CLOSED`.
- M9-V03 : liens optionnels activity/result/correctiveAction/residualRisk.
- M9-V04 : `risk_assessments` + `risk_history` append-only + audit.
- M9-V05 : mitigations `PLANNED, IN_PROGRESS, DONE, CANCELLED`, progression, budget, outcome, vérification.
- M9-V06 : heatmap 5×5 par projectId.

## Résidus / hors périmètre
- Seuils criticité configurables par organisation non implémentés (échelle fixe validée).
- Notifications automatiques escalade risque, matrice dynamique hors MVP.
- Postman M9.
