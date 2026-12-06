<!-- Document de cadrage M9 Risques et mesures d'attenuation. -->
# Cadrage M9 — Risques et mesures d’atténuation

## Métadonnées
- Module : M9 — Risques et mesures d’atténuation
- Source : Catalogue API §10 p.32-33
- Branche : `m9-risques-mesures-attenuation`
- Statut : Finalisé (2026-12-06) — cycle de vie complet (E0-E3 + finalisation V64/V65)
- Date : 2026-12-06

## Périmètre Catalogue (§10)
Enregistre les risques du projet, leur catégorie, probabilité, impact, criticité, responsable, mesures d’atténuation, échéances et risques résiduels.

## Règles métier / validations (SOURCE)
- Criticité = probabilité × impact selon une échelle fixe 1–5 (non configurable sans arbitrage métier) ; seuils MVP fixes : `LOW<=4, MEDIUM<=9, HIGH<=15, CRITICAL<=25`.
- Chaque risque possède catégorie, description, responsable, statut, origine, zone, date d’identification, mesure d’atténuation ou justification documentée.
- Un risque peut être lié à une activité, un résultat, un plan correctif ou un risque résiduel.
- Tout changement de probabilité, impact, criticité ou statut est historisé.

## Endpoints Catalogue
| Méthode | Endpoint | Fonction | Droits indicatifs |
|---|---|---|---|
| GET | `/risks` | projectId, category, status, ownerId, severity (filtres périmètre) | CHEF DE PROJET / SUP / SE |
| POST | `/risks` | créer risque | CHEF DE PROJET / SUP |
| GET | `/risks/{riskId}` | détail | Périmètre projet |
| PATCH | `/risks/{riskId}` | modifier | CHEF DE PROJET |
| GET | `/risks/{riskId}/history` | historique append-only | CHEF DE PROJET / SE / SUP |
| POST | `/risks/{riskId}/assessments` | évaluer probabilité/impact | CHEF DE PROJET / SE |
| GET | `/risks/{riskId}/assessments` | historique évaluations | Périmètre projet |
| GET | `/risks/{riskId}/residual` | consulter risque résiduel | Périmètre projet |
| POST | `/risks/{riskId}/residual` | évaluer risque résiduel | SE / SUP |
| POST | `/risks/{riskId}/mitigations` | créer mesure d’atténuation | CHEF DE PROJET / SE |
| GET | `/risks/{riskId}/mitigations` | lister mesures | Périmètre projet |
| PATCH | `/mitigations/{id}` | modifier mesure/échéance/budget | CHEF DE PROJET / SE |
| POST | `/mitigations/{id}/progress` | actualiser avancement, progression 0-100, preuve UUID | Responsable |
| POST | `/mitigations/{id}/verify` | vérifier mesure (DONE + vérificateur) | SE / SUP |
| POST | `/risks/{riskId}/link-corrective-action` | lier plan correctif | CHEF DE PROJET / COORD |
| POST | `/risks/{riskId}/close` | clôturer avec justification | CHEF DE PROJET / approbateur |
| POST | `/risks/{riskId}/reopen` | rouvrir avec motif | CHEF DE PROJET / approbateur |
| GET | `/risks/heatmap` | matrice probabilité × impact | CHEF DE PROJET / COORD / DIR |

## Contrats JSON de référence (SOURCE)
- Création risque : `projectId, code, title, category, description, origin, zoneId, identifiedAt, probability, impact, ownerId, status, activityId, resultId, correctiveActionId, residualRiskId`.
- Évaluation : `probability, impact, status, comment, type (INITIAL|REASSESSMENT|RESIDUAL), nextReviewAt, previousCriticality`.
- Risque résiduel : probabilité/impact/criticité renseignés par évaluation `RESIDUAL`.
- Mesure : `description, ownerId, dueDate, status, budget, progress (0-100), outcome (PENDING|SUCCESS|FAILED|NOT_APPLICABLE)`.
- Suivi mesure : `progressComment, evidenceDocumentId, status, progress`.

## Arbitrages appliqués (finalisation M9 — V64/V65)
- **M9-V01** : échelle fixe 1-5, criticité = P×I, seuils MVP fixes LOW/MEDIUM/HIGH/CRITICAL (non configurable sans arbitrage métier).
- **M9-V02** : statuts risque `OPEN, UNDER_MONITORING, MITIGATED, CLOSED` ; transitions close/reopen contrôlées.
- **M9-V03** : liens optionnels activity/result/correctif/risque résiduel ; action corrective validée dans le même projet.
- **M9-V04** : historique append-only `risk_history` (sujets `RISK`, `ASSESSMENT`, `MITIGATION`, `MITIGATION_UPDATE`) + audit.
- **M9-V05** : mesures `PLANNED, IN_PROGRESS, DONE, CANCELLED`, progression 0-100, budget, outcome, vérification.
- **M9-V06** : heatmap 5×5 agrégée par périmètre (organisation/projet).
- **M9-V07** : risque résiduel — évaluation `RESIDUAL`, champs probabilité/impact/criticité sur le risque.
- **M9-V08** : permissions M9 complémentaires `risk:history:read`, `risk:status:update`, `risk:verify_mitigation`, `risk:assess_residual` ; mappings opérationnels DIR/COORD/CP/SE/SUP ; ADMIN exclu.

## Hors scope MVP
- Matrice configurable dynamique par organisation (seuils figés MVP).
- Liens résultats/activités riches si entités non encore modélisées.
- Notifications automatiques escalade risque.
