<!-- Document M1_RECETTE_INVENTAIRE.md : inventaire et statut de recette du Module 1 Projets et programmes. -->
# M1 — Recette et inventaire (Projets et programmes)

## 1. Statut

- **Statut lot** : TESTÉ (audits M1-AUDIT et M3-AUDIT : `mvnw verify` vert, tests M1 exécutés sous Docker/Testcontainers).
- **Branche** : `m1-projets-et-programmes`
- **Date** : 2026-12-05 (livraison initiale 2026-12-02 ; audits 2026-12-05)

## 2. Endpoints livrés

| Méthode | Endpoint | Droit | Statut |
|---|---|---|---|
| GET | /api/v1/projects | project:read | Livré |
| POST | /api/v1/projects | project:create | Livré |
| GET | /api/v1/projects/{projectId} | project:read | Livré |
| PATCH | /api/v1/projects/{projectId} | project:update | Livré |
| GET | /api/v1/projects/{projectId}/history | project:read | Livré |
| POST | /api/v1/projects/{projectId}/submit | project:submit | Livré |
| POST | /api/v1/projects/{projectId}/approve | project:approve | Livré |
| POST | /api/v1/projects/{projectId}/suspend | project:suspend | Livré |
| POST | /api/v1/projects/{projectId}/resume | project:suspend | Livré |
| POST | /api/v1/projects/{projectId}/close | project:close | Livré |
| GET | /api/v1/projects/{projectId}/zones | project:read | Livré |
| PUT | /api/v1/projects/{projectId}/zones | project:update | Livré |
| GET | /api/v1/projects/{projectId}/team | project:read | Livré |
| POST | /api/v1/projects/{projectId}/team | project:manage_team | Livré |
| DELETE | /api/v1/projects/{projectId}/team/{assignmentId} | project:manage_team | Livré |
| GET | /api/v1/projects/{projectId}/components | project:read | Livré |
| POST | /api/v1/projects/{projectId}/components | project:manage_structure | Livré |
| PATCH | /api/v1/components/{componentId} | project:manage_structure | Livré |
| POST | /api/v1/components/{componentId}/subcomponents | project:manage_structure | Livré |
| GET | /api/v1/components/{componentId}/subcomponents | project:read | Livré |
| PATCH | /api/v1/subcomponents/{id} | project:manage_structure | Livré |
| GET | /api/v1/projects/{projectId}/activities | project:read | Livré |
| POST | /api/v1/activities | project:manage_structure | Livré |
| GET | /api/v1/activities/{activityId} | project:read | Livré |
| PATCH | /api/v1/activities/{activityId} | project:manage_structure | Livré |
| POST | /api/v1/activities/{activityId}/assignments | project:manage_team | Livré |
| GET | /api/v1/activities/{activityId}/assignments | project:read | Livré |
| DELETE | /api/v1/activities/{activityId}/assignments/{id} | project:manage_team | Livré |
| GET | /api/v1/projects/{projectId}/calendar | project:read | Livré |
| PUT | /api/v1/projects/{projectId}/calendar | project:manage_structure | Livré |
| GET | /api/v1/projects/{projectId}/objectives | project:read | Livré |
| POST | /api/v1/projects/{projectId}/objectives | project:manage_structure | Livré |
| PATCH | /api/v1/objectives/{objectiveId} | project:manage_structure | Livré |
| GET | /api/v1/projects/{projectId}/summary | project:read | Livré |

## 3. Vérifications locales

- `mvnw -DskipTests compile` : BUILD SUCCESS (190 sources).
- `mvnw -DskipTests test-compile` : BUILD SUCCESS (41 tests).
- `ProjectIntegrationTest` : **9/9 PASS** (2026-12-05, Docker/Testcontainers ; dont M1-A7 ci-dessous).
- `ProjectStructureIntegrationTest` : 1/1 PASS (2026-12-02).
- `PartnerIntegrationTest` (4) et `BudgetIntegrationTest` (4) : PASS (audit M1-AUDIT 2026-12-05).

## 4. Arbitrages et résidus

### Arbitrages M1 (défaut appliqué, à revalider métier si besoin)
- V02 Donor/Partner : modèle Donor simple (référence organisation) ; Partner non modélisé en CRUD dédié. **Arbitré par défaut**.
- V03 Permissions/rôles : `project:read/create/update/submit/approve/suspend/close/manage_team/manage_structure` seedées V17, mapping DIR/COORD/CP/SE/SUP/AGENT/FIN/BAIL. **Arbitré par défaut**.
- V04 Clôture BF-M1-10 : contrôles minimaux (statut non EN_PREPARATION, non déjà clôturé). **Arbitré par défaut**.
- V05 Summary : compteurs structure + indicateurs vides tant que M3 absent. **Arbitré par défaut**.
- V06 Historique : table `project_history` dédiée + audit technique `AuditService`. **Arbitré par défaut**.
- V07 `POST /activities` racine avec `projectId` + `subcomponentId`. **Arbitré par défaut**.
- V08 RG-31 partage bailleur/partenaire : hors lot M1. **Arbitré par défaut**.

### Anomalie M1-A7 (audit M3, 2026-12-05) — corrigée
- **M1-A7 (périmètre projet des listes)** : `GET /api/v1/projects` filtrait uniquement par organisation ; une affectation limitée à un projet voyait les métadonnées des autres projets de l'organisation, alors que l'accès direct renvoie 404 (`ScopeGuard.requireProject`). → `ProjectService.list` filtre désormais sur les projets accessibles (affectation projet vs organisation), aligné sur `DashboardService`/`ExecutionService`. Test : `ProjectIntegrationTest.projectListHonorsProjectScopedAssignment` (9/9 PASS, 2026-12-05).

### Résidus ouverts
- Compléter OpenAPI N-09 (exemples/codes réponse détaillés par endpoint).
- Ajouter tests négatifs/périmètre E3 plus exhaustifs.
- Exécuter suite complète CI (verify) sous environnement stable.
