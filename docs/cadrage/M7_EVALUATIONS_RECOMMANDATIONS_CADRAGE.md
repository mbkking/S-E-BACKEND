<!-- Document de cadrage M7 Évaluations et recommandations. -->
# Cadrage M7 — Évaluations et recommandations

## Métadonnées
- Module : M7 — Évaluations et recommandations
- Source : Catalogue API §8 p.26-28
- Branche : `m7-evaluations-recommandations`
- Statut : LIVRÉ (E0 cadrage, en attente validation arbitrages)
- Date : 2026-12-04

## Périmètre Catalogue (§8)
Planifie les évaluations initiales, mi-parcours, finales et d’impact ; organise critères OCDE-CAD, méthodes, questions, constats, preuves, recommandations et suivi de mise en œuvre.

### Règles métier / validations (SOURCE)
- Types : INITIALE, MI_PARCOURS, FINALE, IMPACT.
- Critères OCDE-CAD : pertinence, cohérence, efficacité, efficience, impact, durabilité.
- Constats et recommandations reliés à une preuve, une question ou un critère lorsque disponible.
- Chaque recommandation possède priorité, responsable, échéance et statut de suivi.
- Le rapport publié conserve sa version, sa date et ses pièces justificatives.

### Endpoints Catalogue
| Méthode | Endpoint | Fonction | Droits indicatifs |
|---|---|---|---|
| GET | `/evaluations` | projectId, type, status, from, to | SE / CHEF DE PROJET / DIR lecture |
| POST | `/evaluations` | créer évaluation planifiée | SE |
| GET | `/evaluations/{evaluationId}` | fiche complète | Périmètre projet |
| PATCH | `/evaluations/{evaluationId}` | modifier plan avant approbation | SE |
| POST | `/evaluations/{id}/criteria` | ajouter critère OCDE-CAD | SE |
| GET | `/evaluations/{id}/criteria` | lister critères et appréciations | SE |
| PATCH | `/evaluation-criteria/{id}` | mettre à jour analyse | SE |
| POST | `/evaluations/{id}/questions` | ajouter question d’évaluation | SE |
| POST | `/evaluations/{id}/methods` | enregistrer méthode et échantillonnage | SE |
| POST | `/evaluations/{id}/findings` | enregistrer constat | SE |
| POST | `/findings/{id}/evidence` | lier preuve/document | SE |
| POST | `/evaluations/{id}/recommendations` | créer recommandation | SE |
| GET | `/evaluations/{id}/recommendations` | lister recommandations | SE / CHEF DE PROJET |
| GET | `/recommendations/{id}` | détail recommandation | Périmètre projet |
| PATCH | `/recommendations/{id}` | modifier priorité/description avant clôture | SE |
| POST | `/recommendations/{id}/assign` | affecter responsable et échéance | SE / CHEF DE PROJET |
| POST | `/recommendations/{id}/progress` | mettre à jour exécution | Responsable affecté |
| POST | `/recommendations/{id}/verify` | vérifier mise en œuvre | SE |
| POST | `/evaluations/{id}/submit` | soumettre évaluation | SE |
| POST | `/evaluations/{id}/approve` | approuver rapport | Approbateur |
| POST | `/evaluations/{id}/publish` | publier rapport validé | SE / DIR |
| GET | `/evaluations/{id}/export` | PDF/Word selon gabarits retenus | SE / DIR |

## Arbitrages proposés (à valider avant M7-E1)
- **M7-V01 (workflow évaluation)** : `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED`; modification plan avant approbation; publication conserve version/date.
- **M7-V02 (preuves M10)** : liens preuves/documents stockés en UUID souples (sans FK dure M10) ; endpoint evidence enregistre référence.
- **M7-V03 (workflow recommandation)** : `OPEN -> IN_PROGRESS -> IMPLEMENTED -> VERIFIED` (+ `CANCELLED` MVP), priorité LOW/MEDIUM/HIGH/CRITICAL.
- **M7-V04 (export)** : MVP JSON/CSV ou stub explicite si PDF/Word non disponible ; PDF/Word différé.
- **M7-V05 (critères OCDE-CAD)** : liste contrôlée `PERTINENCE, COHERENCE, EFFICACITE, EFFICIENCE, IMPACT, DURABILITE`.

## Hors scope
- Gabarits Word/PDF avancés, signatures électroniques, moteur de scoring complexe.
