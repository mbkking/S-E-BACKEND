<!-- Document M5_RECETTE_INVENTAIRE.md : inventaire recette du Module 5 Suivi de l'exécution et actions correctives. -->
# Recette — Module 5 (M5) Suivi de l'exécution et actions correctives

## Métadonnées
- Module : M5 — Suivi de l'exécution et actions correctives
- Branche : `m5-suivi-execution-actions-correctives`
- Statut : TESTÉ (tests ciblés PASS)
- Date : 2026-12-03
- Sources : Catalogue API §6 p.812-919

## Livré
- V24 : alignement statuts `project_activities` (PLANNED->PLANIFIEE, check M5), tables `activity_progress`, `corrective_actions`, `corrective_action_updates`.
- V25 : permissions `execution:*`, `progress:*`, `corrective_action:*` et affectations rôles.
- API execution : synthèse projet, timeline activité, activités en retard, variance planning/réalisation.
- API progress : création, modification brouillon, validation, version corrective, historique par activité.
- API corrective actions : CRUD/liste, détail+historique, assignation, mise à jour avancement, clôture avec preuve/commentaire.
- RBAC `@PreAuthorize` + `ScopeGuard` projet + audit.

## Vérification
- `.\mvnw.cmd -DskipTests compile` : BUILD SUCCESS.
- `.\mvnw.cmd "-Dtest=ExecutionIntegrationTest" test` : 7/7 PASS (Docker/Testcontainers).
  - flux progress/corrective action
  - RBAC : AGENT ne peut pas valider un avancement (403)
  - scope : utilisateur autre organisation reçoit 404
  - validation : quantityCompleted manquant => 400
  - RBAC corrective action : AGENT ne peut pas clôturer (403)
  - scope corrective action : autre organisation reçoit 404
  - version corrective : `POST /progress/{id}/corrective` crée un DRAFT versionné

## Résidus / arbitrages à confirmer
- M5-V01 appliqué en MVP : migration additive statuts activité, compatibilité à surveiller côté M1.
- M5-V02 MVP : taux exécution sur quantité planifiée/réalisée ; pondération avancée non implémentée.
- M5-V03 MVP : DRAFT/SUBMITTED/VALIDATED/REJECTED ; version corrective exposée via `POST /api/v1/progress/{progressId}/corrective` (extension MVP documentée).
- M5-V04 : `riskId` référence souple (M9 non livré).
- M5-V05 : preuves JSONB UUID (M10 non livré).
- `GET /activities/overdue` sans `projectId` : optimisé via projets accessibles par affectations (org/projet).
- OpenAPI N-09 : annotations réponses/schémas clés M5 ajoutées ; complétude globale transversale restante.
- Postman M5 ajouté et versionné dans `postman-auth-collection.json`.
