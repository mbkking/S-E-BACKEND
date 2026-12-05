<!-- Document M1_RECETTE_INVENTAIRE.md : inventaire et statut de recette du Module 1 Projets et programmes. -->
# M1 — Recette et inventaire (Projets et programmes)

## 1. Statut

- **Statut lot** : TESTÉ — finalisation M1 appliquée en **V53** le 2026-12-05.
- **Branche** : `m1-projets-et-programmes`
- **Date** : 2026-12-05 (livraison initiale 2026-12-02 ; audits M1/M3 2026-12-05 ; finalisation 2026-12-05)
- **Preuve** : `mvnw.cmd -B verify` → `BUILD SUCCESS`, **315 tests**, 0 échec, 0 erreur (Docker/Testcontainers PostgreSQL 18.4, 53 migrations).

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
| POST | /api/v1/projects/{projectId}/start | project:start | Livré (V53) |
| POST | /api/v1/projects/{projectId}/return | project:return | Livré (V53) |
| POST | /api/v1/projects/{projectId}/reject | project:reject | Livré (V53) |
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
| GET | /api/v1/projects/{projectId}/documents | document:read | Livré (M10) |
| GET | /api/v1/donors | project:read | Livré (V53) |
| POST | /api/v1/donors | project:update | Livré (V53) |
| GET | /api/v1/donors/{donorId} | project:read | Livré (V53) |
| PATCH | /api/v1/donors/{donorId} | project:update | Livré (V53) |
| POST | /api/v1/donors/{donorId}/archive | project:update | Livré (V53) |
| POST | /api/v1/donors/{donorId}/restore | project:update | Livré (V53) |
| GET | /api/v1/partners | project:read | Livré (V53) |
| POST | /api/v1/partners | project:update | Livré (V53) |
| GET | /api/v1/partners/{partnerId} | project:read | Livré (V53) |
| PATCH | /api/v1/partners/{partnerId} | project:update | Livré (V53) |
| POST | /api/v1/partners/{partnerId}/archive | project:update | Livré (V53) |
| POST | /api/v1/partners/{partnerId}/restore | project:update | Livré (V53) |
| GET | /api/v1/projects/{projectId}/partners | project:read | Livré |
| PUT | /api/v1/projects/{projectId}/partners | project:update | Livré |
| POST | /api/v1/projects/{projectId}/partners | project:update | Livré |
| DELETE | /api/v1/projects/{projectId}/partners/{partnerId} | project:update | Livré |

## 3. Vérifications locales (2026-12-05)

| Vérification | Résultat |
|---|---|
| `mvnw.cmd -DskipTests compile` | BUILD SUCCESS (542 sources). |
| `mvnw.cmd -B -DskipTests test-compile` | BUILD SUCCESS (60 classes de test). |
| `mvnw.cmd -B verify` | BUILD SUCCESS, **315 tests**, 0 échec, 0 erreur, 53 migrations appliquées. |
| `ProjectIntegrationTest` | **13/13 PASS** (brouillon, workflow submit/approve/start/return/reject/suspend/resume/close, RG-03, zones, périmètre, fiche non modifiable après soumission). |
| `ProjectStructureIntegrationTest` | **5/5 PASS** (zones hiérarchiques, niveau le plus profond, chaîne incohérente, déduplication, filtres zone, équipe, composantes, activités, calendrier, objectifs, summary). |
| `DonorIntegrationTest` | **3/3 PASS** (CRUD/unicité/archivage/restauration, blocage si projet ouvert, scoping organisation). |
| `PartnerIntegrationTest` | **7/7 PASS** (CRUD/unicité/archivage, blocage si lien projet actif, scoping organisation, liens projet, RBAC/périmètre). |
| `BudgetIntegrationTest` / `ProjectShareIntegrationTest` | 4/4 PASS chacun (non-régression). |
| Flyway | `FlywayMigrationIntegrationTest` et `SeBackendApplicationTests` alignés sur **V53**. |

## 4. Arbitrages et résidus

### Arbitrages M1 (résolus)

| ID | Sujet | Décision appliquée |
|---|---|---|
| M1-V01 | Alignement `projects` V3 | Option A additive : extension `projects` + tables M1 (V15/V16/V53), FK existantes conservées. |
| M1-V02 | Modèle Donor/Partner | `Donor` = bailleur financier ; `Partner` = mise en œuvre (`IMPLEMENTATION`), institutionnel (`INSTITUTIONAL`), autre (`OTHER`) ; CRUD dédiés. |
| M1-V03 | Permissions/rôles | V17 + V53 : `project:read/create/update/submit/approve/start/return/reject/suspend/close/manage_team/manage_structure` ; `DIR/COORD/CP` pour `start`, `DIR/COORD` pour `return/reject`. |
| M1-V04 | Clôture BF-M1-10 | Statut engagé, non déjà clôturé, note de clôture ; pas de contrôle de complétude bloquant en M1. |
| M1-V05 | Summary | Compteurs structure + données M1 ; les indicateurs restent vides tant que M3 n'est pas branché. |
| M1-V06 | Historique | Table `project_history` dédiée + audit technique `AuditService`. |
| M1-V07 | `POST /activities` | Racine `/activities` avec `projectId` + `subcomponentId`. |
| M1-V08 | RG-31 partage bailleur/partenaire | Hors M1 ; les partages projet A1.2 restent en lecture seule. |

### Corrections d'audit intégrées

- **M1-A1** — IDOR `PartnerService` projet-partenaire : `ScopeGuard.requireProject` sur les 4 opérations (corrigé).
- **M1-A2** — Absence de tests partenaires/budget : `PartnerIntegrationTest` et `BudgetIntegrationTest` ajoutés.
- **M1-A5** — Partenaires multi-organisations : `partners.organization_id` ajouté et scoping appliqué (V53).
- **M1-A7** — Périmètre des listes projet : `ProjectService.list` filtre sur les projets accessibles (affectation projet vs organisation).
- **M1-A6** — Test structure monolithique : segmenté en 5 tests ciblés.

### Résidus ouverts (non bloquants)

- Compléter OpenAPI N-09 (exemples/codes réponse détaillés par endpoint) et régénérer `docs/openapi/openapi.json`.
- Preuve de recette CI stable (`verify`) sur environnement dédié.
- RG-31 partage bailleur/partenaire (hors M1).
