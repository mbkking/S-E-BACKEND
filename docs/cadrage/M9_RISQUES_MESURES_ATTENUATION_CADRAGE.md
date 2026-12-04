<!-- Document de cadrage M9 Risques et mesures d'attenuation. -->
# Cadrage M9 — Risques et mesures d’atténuation

## Métadonnées
- Module : M9 — Risques et mesures d’atténuation
- Source : Catalogue API §10 p.32-33
- Branche : `m9-risques-mesures-attenuation`
- Statut : E0 cadrage (arbitrages à valider)
- Date : 2026-12-04

## Périmètre Catalogue (§10)
Enregistre les risques du projet, leur catégorie, probabilité, impact, criticité, responsable, mesures d’atténuation, échéances et risques résiduels.

## Règles métier / validations (SOURCE)
- Criticité = probabilité × impact selon une échelle et des seuils configurés ; l’échelle 1–5 est une proposition à valider.
- Chaque risque possède catégorie, description, responsable, statut et mesure d’atténuation ou justification documentée.
- Un risque peut être lié à une activité, un résultat, un plan correctif ou un risque résiduel.
- Tout changement de probabilité, impact, criticité ou statut est historisé.

## Endpoints Catalogue
| Méthode | Endpoint | Fonction | Droits indicatifs |
|---|---|---|---|
| GET | `/risks` | projectId, category, status, ownerId, severity | CHEF DE PROJET / SUP / SE |
| POST | `/risks` | créer risque | CHEF DE PROJET / SUP |
| GET | `/risks/{riskId}` | détail et historique | Périmètre projet |
| PATCH | `/risks/{riskId}` | modifier description/catégorie/responsable | CHEF DE PROJET |
| POST | `/risks/{riskId}/assessments` | enregistrer probabilité et impact | CHEF DE PROJET / SE |
| GET | `/risks/{riskId}/assessments` | historique évaluations | Périmètre projet |
| POST | `/risks/{riskId}/mitigations` | créer mesure d’atténuation | CHEF DE PROJET |
| GET | `/risks/{riskId}/mitigations` | lister mesures | Périmètre projet |
| PATCH | `/mitigations/{id}` | modifier mesure/échéance | CHEF DE PROJET |
| POST | `/mitigations/{id}/progress` | actualiser avancement et preuve | Responsable |
| POST | `/risks/{riskId}/link-corrective-action` | lier plan correctif | CHEF DE PROJET / COORD |
| POST | `/risks/{riskId}/close` | clôturer avec justification | CHEF DE PROJET / approbateur |
| POST | `/risks/{riskId}/reopen` | rouvrir avec motif | CHEF DE PROJET / approbateur |
| GET | `/risks/heatmap` | matrice probabilité × impact | CHEF DE PROJET / COORD / DIR |

## Contrats JSON de référence (SOURCE)
- Création risque : `projectId, code, title, category, description, probability, impact, ownerId, status`.
- Mesure d’atténuation : `description, ownerId, dueDate, status`.

## Arbitrages proposés (à valider avant M9-E1)
- **M9-V01 (échelle/criticité)** : échelle 1-5 pour probabilité/impact ; criticité = `probability * impact` (1-25). Seuils MVP : `LOW<=4, MEDIUM<=9, HIGH<=15, CRITICAL<=25`.
- **M9-V02 (statuts risque)** : `OPEN, UNDER_MONITORING, MITIGATED, CLOSED` (MVP) ; close/reopen avec justification/motif historisés.
- **M9-V03 (liens)** : `activityId`/`resultId`/`correctiveActionId`/`residualRiskId` optionnels ; `correctiveActionId` et `residualRiskId` UUID FK souples/MVP si cible absente selon contexte ; `link-corrective-action` crée lien explicite.
- **M9-V04 (historisation)** : table `risk_assessments` historise probabilité/impact/criticité/statut/commentaire ; changements statut PATCH/close/reopen aussi audités.
- **M9-V05 (mesures)** : `PLANNED, IN_PROGRESS, DONE, CANCELLED` ; progress avec commentaire/preuve UUID souple (M10).
- **M9-V06 (heatmap)** : agrégation par projet/périmètre, cellules count par probabilité×impact.

## Hors scope MVP
- Matrice configurable dynamique par organisation (seuils figés MVP).
- Liens résultats/activités riches si entités non encore modélisées.
- Notifications automatiques escalade risque.
