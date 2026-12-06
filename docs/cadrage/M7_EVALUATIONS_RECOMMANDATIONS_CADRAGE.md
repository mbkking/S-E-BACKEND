<!-- Document de cadrage M7 Évaluations et recommandations. -->
# Cadrage M7 — Évaluations et recommandations

## Métadonnées
- Module : M7 — Évaluations et recommandations
- Source : Catalogue API §8 p.26-28
- Branche : `main`
- Statut : **TERMINÉ** (V60+V61, 2026-12-06)
- Date : 2026-12-06

## Périmètre Catalogue (§8)
Planifie les évaluations initiales, mi-parcours, finales et d'impact ; organise critères OCDE-CAD, méthodes, questions, constats, preuves, recommandations et suivi de mise en œuvre jusqu'à la clôture.

### Règles métier / validations (SOURCE)
- Types : `INITIALE`, `MI_PARCOURS`, `FINALE`, `IMPACT`.
- Critères OCDE-CAD : pertinence, cohérence, efficacité, efficience, impact, durabilité.
- Une évaluation porte un objectif, une méthodologie, un périmètre, une période planifiée et une période réelle, une équipe d'évaluateurs et un évaluateur principal.
- Le plan (critères, questions, méthodes) et les constats ne sont modifiables qu'avant la soumission (`PLANNED`/`DRAFT`).
- Les questions peuvent être obligatoires, pondérées, typées (`TEXT`, `YES_NO`, `SCALE`, `NUMBER`, `DATE`, `SELECT`, `MULTI_SELECT`) avec options et justification.
- Chaque constat porte un critère, une description, une analyse, une source, une importance (`LOW/MEDIUM/HIGH/CRITICAL`) et peut être relié à une question et à des preuves.
- Une preuve est soit un document M10 (`documentId` souple), soit une référence externe (`reference`), avec source, titre et note.
- Chaque recommandation possède description, action proposée, priorité, responsable, échéance, statut de suivi, avancement, preuve de mise en œuvre, vérification et clôture.
- Une recommandation peut être reliée à un constat. Une recommandation close ou annulée est terminale.
- Le rapport publié conserve sa version, sa date, son auteur et un instantané JSON des données ; les versions sont consultables.

### Workflow effectif

**Évaluation** : `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED`.

| Transition | Endpoint | Règle |
|---|---|---|
| Planifier | `POST /evaluations` | Projet dans le périmètre, type contrôlé, période cohérente. |
| Démarrer | `POST /evaluations/{id}/start` | Uniquement depuis `PLANNED`. Renseigne le début réel. |
| Soumettre | `POST /evaluations/{id}/submit` | Depuis `PLANNED`/`DRAFT` : période planifiée, au moins un critère, une méthode et toutes les questions obligatoires répondues. |
| Rejeter | `POST /evaluations/{id}/reject` | Depuis `SUBMITTED` : motif obligatoire, retour en `DRAFT`. |
| Approuver | `POST /evaluations/{id}/approve` | Depuis `SUBMITTED` : commentaire de validation conservé. |
| Publier | `POST /evaluations/{id}/publish` | Depuis `APPROVED` : horodatage, auteur et version de rapport persistés. |

**Recommandation** : `OPEN -> IN_PROGRESS -> IMPLEMENTED -> VERIFIED -> CLOSED` (+ `CANCELLED`).

| Transition | Endpoint | Règle |
|---|---|---|
| Affecter | `POST /recommendations/{id}/assign` | Responsable et échéance ; recommandation non terminale. |
| Avancer | `POST /recommendations/{id}/progress` | Responsable affecté ou encadrant (`recommendation:update/assign`), avancement 0-100, statut limité à `OPEN/IN_PROGRESS/IMPLEMENTED`. |
| Mettre en œuvre | `POST /recommendations/{id}/implement` | Depuis `OPEN`/`IN_PROGRESS`, avancement forcé à 100 %, commentaire et preuves. |
| Vérifier | `POST /recommendations/{id}/verify` | Uniquement depuis `IMPLEMENTED`, commentaire et preuves de vérification. |
| Clôturer | `POST /recommendations/{id}/close` | Uniquement depuis `VERIFIED`. |
| Annuler | `POST /recommendations/{id}/cancel` | Recommandation non terminale, motif obligatoire. |

### Endpoints livrés
| Méthode | Endpoint | Fonction |
|---|---|---|
| GET | `/evaluations` | Liste filtrée (projectId, type, status, from, to), paginée et limitée au périmètre. |
| POST | `/evaluations` | Créer une évaluation planifiée. |
| GET / PATCH | `/evaluations/{id}` | Fiche complète / modifier le plan avant soumission. |
| POST | `/evaluations/{id}/start` | Démarrer la réalisation. |
| POST | `/evaluations/{id}/submit` | Soumettre pour validation. |
| POST | `/evaluations/{id}/reject` | Retourner en brouillon avec motif. |
| POST | `/evaluations/{id}/approve` | Approuver le rapport. |
| POST | `/evaluations/{id}/publish` | Publier et archiver la version du rapport. |
| GET | `/evaluations/{id}/history` | Historique append-only du workflow. |
| GET | `/evaluations/{id}/report` | Rapport complet (score pondéré, critères, questions, constats, preuves, recommandations, historique). |
| GET | `/evaluations/{id}/report-versions` | Versions publiées du rapport. |
| GET | `/evaluations/{id}/evaluators` | Équipe d'évaluation. |
| POST | `/evaluations/{id}/evaluators` | Affecter un évaluateur (`LEAD/MEMBER/EXPERT/OBSERVER`). |
| PATCH / DELETE | `/evaluations/{id}/evaluators/{evaluatorId}` | Changer le rôle / retirer un évaluateur. |
| POST / GET | `/evaluations/{id}/criteria` | Ajouter / lister les critères OCDE-CAD (note, valeur 0-5, pondération, source, justification). |
| PATCH | `/evaluation-criteria/{id}` | Modifier un critère. |
| POST / GET | `/evaluations/{id}/questions` | Ajouter / lister les questions et réponses. |
| PATCH / DELETE | `/evaluation-questions/{id}` | Modifier / supprimer une question. |
| POST | `/evaluation-questions/{id}/response` | Répondre selon le type et les options. |
| POST / GET | `/evaluations/{id}/methods` | Ajouter / lister les méthodes et échantillonnages. |
| PATCH / DELETE | `/evaluation-methods/{id}` | Modifier / supprimer une méthode. |
| POST / GET | `/evaluations/{id}/findings` | Ajouter / lister les constats. |
| PATCH / DELETE | `/evaluation-findings/{id}` | Modifier / supprimer un constat. |
| POST / GET | `/findings/{id}/evidence` | Lier / lister les preuves d'un constat. |
| DELETE | `/evaluation-evidence/{id}` | Supprimer une preuve. |
| POST / GET | `/evaluations/{id}/recommendations` | Créer / lister les recommandations d'une évaluation. |
| GET | `/recommendations` | Liste transversale filtrée (projectId, status, ownerId, overdue). |
| GET | `/recommendations/summary` | Suivi agrégé (ouverts, en cours, mis en œuvre, vérifiés, clos, annulés, en retard). |
| GET / PATCH | `/recommendations/{id}` | Détail / modifier avant clôture. |
| POST | `/recommendations/{id}/assign` | Affecter responsable et échéance. |
| POST | `/recommendations/{id}/progress` | Mettre à jour l'avancement. |
| POST | `/recommendations/{id}/implement` | Marquer la mise en œuvre. |
| POST | `/recommendations/{id}/verify` | Vérifier la mise en œuvre. |
| POST | `/recommendations/{id}/close` | Clôturer. |
| POST | `/recommendations/{id}/cancel` | Annuler avec motif. |
| GET | `/recommendations/{id}/updates` | Historique de suivi de la recommandation. |
| GET | `/evaluations/{id}/export?format=json\|csv\|pdf\|docx` | Export réel du rapport (JSON, CSV, PDF, Word). |

## Arbitrages validés
- **M7-V01 (workflow évaluation)** : `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED` ; modification du plan avant soumission ; rejet motivé ; publication conservant version/date/auteur.
- **M7-V02 (preuves M10)** : liens preuves/documents stockés en UUID souples (sans FK dure M10) et références externes acceptées.
- **M7-V03 (workflow recommandation)** : `OPEN -> IN_PROGRESS -> IMPLEMENTED -> VERIFIED -> CLOSED` (+ `CANCELLED`), priorité `LOW/MEDIUM/HIGH/CRITICAL`.
- **M7-V04 (export)** : JSON, CSV, PDF et Word réellement générés. Le PDF est produit sans dépendance externe (polices Type1, pagination, encodage Windows-1252) ; le Word utilise Apache POI déjà présent.
- **M7-V05 (critères OCDE-CAD)** : liste contrôlée `PERTINENCE, COHERENCE, EFFICACITE, EFFICIENCE, IMPACT, DURABILITE`.
- **M7-V06 (équipe)** : table `evaluation_evaluators` avec rôles ; l'évaluateur principal (`lead_evaluator_id`) reste synchronisé avec le rôle `LEAD`.
- **M7-V07 (traçabilité)** : historique du workflow, historique des recommandations et versions de rapport persistés.

## Hors scope
- Gabarits Word/PDF avancés (mise en page riche, signatures), signature électronique, moteur de scoring complexe.
- Gestion documentaire complète M10 : les preuves restent des références souples.
