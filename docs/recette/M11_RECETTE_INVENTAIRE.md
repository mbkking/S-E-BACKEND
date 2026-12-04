<!-- Recette et inventaire M11 services transversaux. -->
# Recette M11 — Services transversaux

## Périmètre livré
- Migrations V36/V37 : `organization_settings`, `notification_preferences`, `report_jobs`, `import_jobs`, permissions M11 et affectations rôles.
- Domaine/application : `TransversalService` (settings, risk-matrix, préférences notifications, rapports, imports, statut exports), stockage artefacts via abstraction M10 `ObjectStorageService`.
- API Catalogue §12 MVP : `/reports/generate`, `/reports`, `/reports/{id}`, `/reports/{id}/download`, `/reports/{id}/publish`, `/imports/projects|beneficiaries|indicators`, `/imports/{jobId}`, `/imports/{jobId}/errors`, `/settings`, `PATCH /settings`, `/settings/risk-matrix` GET/PUT, `/notifications/preferences` GET/PUT, `/exports/{jobId}`.
- Compatibilité : suppression du stub M4 `GET /api/v1/imports/{jobId}` (ImportController collection) au profit du statut import transversal M11 ; `POST /api/v1/imports/collections` conservé.

## Vérification exécutée
- `mvnw -DskipTests compile` : BUILD SUCCESS.
- `mvnw -Dtest=TransversalIntegrationTest test` : 1/1 PASS (Docker/Testcontainers).

## Résidus / hors MVP
- Génération rapports lourds asynchrone réelle (worker/queue) ; MVP synchrone borné.
- Imports réels domaine (projets/bénéficiaires/indicateurs) avec upsert métier complet ; MVP parse CSV ligne par ligne, compteurs/erreurs, pas d'upsert domaine.
- URL signée courte durée native ; MVP téléchargement contrôlé authentifié.
- Notification delivery (email/in-app/push) ; MVP préférences persistées uniquement.
- Risk-matrix branchée dynamiquement au calcul M9 (actuellement valeur par défaut exposée ; intégration calcul à faire prudemment).
- Rétention jobs/artifacts, formats XLSX/PDF avancés, OpenAPI N-09 détaillé, tests négatifs RBAC/scope.
