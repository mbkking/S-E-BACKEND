<!-- Document M5_RECETTE_INVENTAIRE.md : inventaire recette du Module 5 Suivi de l'exécution et actions correctives. -->
# Recette — Module 5 (M5) Suivi de l'exécution et actions correctives

## Métadonnées
- Module : M5 — Suivi de l'exécution et actions correctives
- Branche : `m5-suivi-execution-actions-correctives`
- Statut : FINALISÉ / TESTÉ (suite complète verte)
- Date : 2026-12-03 (finalisation 2026-12-06)
- Sources : Catalogue API §6 p.812-919
- Migration : V24/V25 (socle) + **V57** (finalisation additive)

## Livré (M5-FINAL)

### Suivi des activités
- Activité : projet, composante, sous-composante, responsable, zone, dates prévues (`startDate`/`endDate`), dates réelles (`actualStartDate`/`actualEndDate`), quantité planifiée, quantité validée, unité, taux d'avancement, statut, justificatifs (`evidenceDocumentIds`), blocage (`blocked`, `blockedReason`).
- API `GET /projects/{projectId}/execution` : synthèse par activité et par composante, taux d'exécution, restant à réaliser, retards, blocages, cohérence de complétion, nombre d'actions correctives ouvertes.
- API `GET /activities/{activityId}/timeline` : jalons, dates prévues/réelles, retards, avancements et preuves.

### Progression et règles de calcul
- `activity_progress` : déclaration, modification d'un brouillon/rejeté, soumission, validation, rejet motivé, version corrective.
- Workflow `DRAFT → SUBMITTED → VALIDATED/REJECTED` ; validation uniquement depuis `SUBMITTED` ; `VALIDATED` immuable (409) ; reprise par version corrective (`correctiveOfProgressId`, `versionNumber`).
- Taux d'exécution = quantité validée / quantité planifiée × 100 ; agrégation composante/projet par moyenne pondérée (`weight`, défaut 1).
- Passage automatique `ACHEVEE` lorsque la quantité validée atteint la planifiée ; réouverture si une version corrective repasse sous 100 % ; cohérence exposée dans `completionConsistent`.
- `POST /activities/{activityId}/complete` refuse une clôture si la quantité validée est insuffisante ou si des jalons actifs ne sont pas terminés (409).
- Séparation stricte avec le taux d'atteinte indicateur M3 (RG-21) : aucun calcul M3 réutilisé.

### Écarts et retards
- `GET /activities/overdue` : retards filtrés par projet/périmètre.
- `GET /projects/{projectId}/execution/variance` : retards, écarts de réalisation (`quantityGap`), objectifs non atteints, activités bloquées, causes et actions correctives liées.
- Détection : date de fin prévue dépassée et statut non terminal, quantité validée < planifiée, blocage explicite ou retard non couvert.

### Actions correctives
- `corrective_actions` : motif, cause, description, responsable, échéance, priorité, statut, avancement 0-100, preuves, vérification, clôture, historique.
- Relations : activité (FK dure), projet (FK dure), risque (référence souple M9), recommandation d'évaluation (référence souple M7), avec contrôle d'appartenance projet/organisation.
- Workflow `OPEN → IN_PROGRESS → DONE`, plus `CANCELLED` (terminaux). Clôture et annulation via endpoints dédiés ; vérification séparée (`POST /{id}/verify`).
- Historique append-only typé : `CREATED`, `UPDATED`, `ASSIGNED`, `PROGRESS`, `VERIFIED`, `CLOSED`, `CANCELLED`, avec preuves.
- Filtres de liste : `projectId`, `status`, `ownerId`, `activityId`, `riskId`, `recommendationId`, `dueBefore`, avec filtrage par projets accessibles (anti-fuite multi-tenant).

### Missions terrain
- Création, objectif, projet, zone, équipe, responsable, dates prévues/réelles, programme, compte rendu, constats, justificatifs, statut, validation.
- Workflow `PLANNED → IN_PROGRESS → DONE → VALIDATED`, plus `CANCELLED` ; validation réservée aux encadrants.
- Contrôles : utilisateurs/zone du projet et de l'organisation, dates cohérentes, mission terminée avant validation.

### Workflow et permissions
- `@PreAuthorize` sur chaque opération, `ScopeGuard` projet et audit de chaque transition.
- Nouvelles permissions V57 : `field_mission:read/create/update/validate`, `corrective_action:verify` ; jamais accordées à ADMIN (V52).
- Contrôle propriétaire/gestionnaire pour l'avancement des actions correctives.

## Vérification

- `.\mvnw.cmd -B verify` : **BUILD SUCCESS, 340 tests**, 0 échec, 0 erreur, jar empaqueté (2026-12-06).
- `ExecutionIntegrationTest` : **16/16 PASS**.
  - flux progress + action corrective (création, soumission, validation, vérification, clôture, historique) ;
  - transitions invalides (validation d'un brouillon 409, rejet sans motif 400, rejet puis resoumission) ;
  - calcul du taux (40 % puis 100 %), passage automatique `ACHEVEE`, complétion refusée sans quantité validée ;
  - retards et blocages exposés (`overdue`, variance, causes) ;
  - vérification puis annulation d'action corrective, conflit après clôture ;
  - filtres de liste par activité ;
  - cycle de vie mission terrain et validation ;
  - RBAC : AGENT peut déclarer/soumettre mais ne peut ni valider un avancement ni valider une mission (403) ; AGENT ne peut pas clôturer une action corrective (403) ;
  - périmètre : autre organisation = 404 sur exécution et action corrective ;
  - version corrective d'avancement ;
  - absence de permission `execution:read` = 403 ; mission sans jeton = 401.
- `ProjectIntegrationTest` : **13/13 PASS** (dont complétion d'activité et jalons, non-régression M1).
- `FlywayMigrationIntegrationTest` 3/3 et `SeBackendApplicationTests` 3/3 (V57).
- OpenAPI régénéré depuis `/v3/api-docs` : **291 paths, 432 schémas** (submit/reject/verify/cancel/validate mission inclus).

## Résidus / arbitrages assumés
- M5-V02 : calcul sur quantités validées/planifiées, sans conversion d'unité ; pondération avancée par unité non implémentée.
- M5-V04 : `riskId`/`recommendationId` en références souples contrôlées applicativement, sans FK dure.
- M5-V05 : preuves `evidenceDocumentIds` JSONB ; contrôle d'existence documentaire M10 non systématique.
- Export de rapport M5 et tableau de bord dédié non inclus (couverts par M11/M12).
- Les listes d'actions correctives respectent les affectations projet/organisation ; les partages M0 ne sont pas encore pris en compte (observation commune M3/M4).
