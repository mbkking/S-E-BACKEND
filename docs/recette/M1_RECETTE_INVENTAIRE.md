<!-- Document M1_RECETTE_INVENTAIRE.md : inventaire et statut de recette du Module 1 Projets et programmes. -->
# M1 — Recette et inventaire (Projets et programmes)

## 1. Statut

- **Statut lot** : LIVRÉ localement (compile/test-compile OK). Exécution tests intégration bloquée dans l'environnement courant (Docker/Testcontainers indisponible).
- **Branche** : `m1-projets-et-programmes`
- **Date** : 2026-12-02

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
- `ProjectIntegrationTest` (E2) : écrit, non exécuté (Docker indisponible).
- `ProjectStructureIntegrationTest` (E3) : écrit, non exécuté (Docker indisponible).

## 4. Résidus / à valider

- Exécuter tests intégration M1 sous Docker.
- Compléter OpenAPI N-09 (exemples/codes réponse détaillés par endpoint).
- Valider mapping permissions/rôles métier (V03).
- Vérifier contrôles de clôture métier BF-M1-10 (V04).
- Confirmer contenu summary avant M3 (V05).
- Confirmer modèle historique projet vs audit (V06).
- Décider RG-31 partage bailleur/partenaire (V08).
