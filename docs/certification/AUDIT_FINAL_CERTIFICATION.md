# Audit final / certification backend S&E

Date: 2026-12-06  
Branche: `main` (local, changements M11 non committ?s au moment du rapport)  
Base de v?rit?: code + migrations + tests ex?cut?s + OpenAPI g?n?r?e.

## 1. R?sultat de v?rification (preuves)

| Contr?le | R?sultat | Preuve |
|---|---|---|
| Compilation | PASS | `mvnw -q -DskipTests clean test-compile` |
| Tests cibl?s M10 | PASS | `DocumentIntegrationTest` 8/8 |
| Tests cibl?s M11 | PASS | `TransversalIntegrationTest` 6/6, `M11TransversalFinalizationIntegrationTest` 2/2 |
| Tests cibl?s Flyway/Boot | PASS | `FlywayMigrationIntegrationTest` + `SeBackendApplicationTests` inclus (24/24 cibl?s) |
| `mvnw clean verify` complet | **PASS** | **BUILD SUCCESS**, **365 tests**, 0 ?chec, 0 erreur (PostgreSQL 18.4/Testcontainers) |
| Migrations Flyway | PASS | appliqu?es jusqu?? **V68** (`68` migrations) en tests/boot |
| OpenAPI g?n?r?e depuis contr?leurs | PASS | `docs/openapi/openapi.json` r?g?n?r? (`/v3/api-docs`) : **337 paths, 492 schemas** |

> Note: PowerShell peut retourner un code de sortie 1 alors que Maven affiche `BUILD SUCCESS` (warnings Mockito stderr). La preuve retenue est la ligne `BUILD SUCCESS` + compteurs tests.

## 2. Inventaire technique (code)

- Migrations Flyway: **68** (V1..V68)
- Contr?leurs: **45**
- Services applicatifs (`*Service.java`): **42**
- DTO API (`api/dto/*.java`): **263**
- Entit?s JPA (`@Entity`): **89**
- Enums domaine: **46**
- Endpoints d?tect?s (scan contr?leurs): **390** (OpenAPI paths: 337)

### Migrations
- `V10__create_audit_events.sql`
- `V11__create_audit_immutability.sql`
- `V12__seed_permissions.sql`
- `V13__seed_system_roles.sql`
- `V14__create_indexes_and_constraints.sql`
- `V15__extend_projects_for_m1.sql`
- `V16__create_m1_project_structure.sql`
- `V17__seed_m1_project_permissions.sql`
- `V18__create_m2_logframe_tables.sql`
- `V19__seed_m2_logframe_permissions.sql`
- `V1__create_organizations.sql`
- `V20__create_m3_indicator_tables.sql`
- `V21__seed_m3_indicator_permissions.sql`
- `V22__create_m4_forms_submissions_tables.sql`
- `V23__seed_m4_form_permissions.sql`
- `V24__create_m5_execution_tables.sql`
- `V25__seed_m5_execution_permissions.sql`
- `V26__create_m6_dashboard_tables.sql`
- `V27__seed_m6_dashboard_permissions.sql`
- `V28__create_m7_evaluation_tables.sql`
- `V29__seed_m7_evaluation_permissions.sql`
- `V2__create_reference_geography.sql`
- `V30__create_m8_beneficiary_tables.sql`
- `V31__seed_m8_beneficiary_permissions.sql`
- `V32__create_m9_risk_tables.sql`
- `V33__seed_m9_risk_permissions.sql`
- `V34__create_m10_document_tables.sql`
- `V35__seed_m10_document_permissions.sql`
- `V36__create_m11_transversal_tables.sql`
- `V37__seed_m11_transversal_permissions.sql`
- `V38__create_partners_tables.sql`
- `V39__add_form_lifecycle_columns.sql`
- `V3__create_projects_scope_anchor.sql`
- `V40__create_milestones_and_activity_lifecycle.sql`
- `V41__create_household_lineage.sql`
- `V42__create_field_missions.sql`
- `V43__report_workflow.sql`
- `V44__project_shares.sql`
- `V45__approval_delegations.sql`
- `V46__budget_light.sql`
- `V47__erasure_requests.sql`
- `V48__user_mfa.sql`
- `V49__seed_share_and_erasure_permissions.sql`
- `V4__create_users.sql`
- `V50__add_project_id_to_sync_receipts.sql`
- `V51__restrict_admin_read_permissions.sql`
- `V52__module0_arbitrations_scope.sql`
- `V53__finalize_m1_projects_donors_partners.sql`
- `V54__finalize_m2_logframe_theory_workflow.sql`
- `V55__finalize_m3_indicators_targets_realisations.sql`
- `V56__finalize_m4_collection_sync_attachments_imports.sql`
- `V57__finalize_m5_execution_actions_correctives.sql`
- `V58__finalize_m6_dashboards_analytics.sql`
- `V59__complete_m6_dashboard_role_mappings.sql`
- `V5__create_roles_permissions.sql`
- `V60__finalize_m7_evaluations_recommendations.sql`
- `V61__complete_m7_evaluation_permissions.sql`
- `V62__finalize_m8_beneficiaries_households_interventions.sql`
- `V63__complete_m8_beneficiary_permissions.sql`
- `V64__finalize_m9_risks_mitigations_residuals.sql`
- `V65__complete_m9_risk_permissions.sql`
- `V66__finalize_m10_document_storage_security.sql`
- `V67__complete_m10_document_permissions.sql`
- `V68__finalize_m11_transversal_jobs_sharing.sql`
- `V6__create_user_role_assignments.sql`
- `V7__create_auth_sessions_refresh_tokens.sql`
- `V8__create_password_reset_tokens.sql`
- `V9__create_login_attempts.sql`

### Contr?leurs
- `src/main/java/com/ong/se/beneficiary/api/BeneficiaryController.java`
- `src/main/java/com/ong/se/beneficiary/api/ErasureController.java`
- `src/main/java/com/ong/se/collection/api/AttachmentController.java`
- `src/main/java/com/ong/se/collection/api/FormController.java`
- `src/main/java/com/ong/se/collection/api/ImportController.java`
- `src/main/java/com/ong/se/collection/api/SubmissionController.java`
- `src/main/java/com/ong/se/collection/api/SyncController.java`
- `src/main/java/com/ong/se/dashboard/api/DashboardController.java`
- `src/main/java/com/ong/se/document/api/DocumentController.java`
- `src/main/java/com/ong/se/evaluation/api/EvaluationController.java`
- `src/main/java/com/ong/se/execution/api/CorrectiveActionController.java`
- `src/main/java/com/ong/se/execution/api/ExecutionController.java`
- `src/main/java/com/ong/se/execution/api/FieldMissionController.java`
- `src/main/java/com/ong/se/health/HealthController.java`
- `src/main/java/com/ong/se/identity/api/ApprovalDelegationController.java`
- `src/main/java/com/ong/se/identity/api/AuditController.java`
- `src/main/java/com/ong/se/identity/api/AuthController.java`
- `src/main/java/com/ong/se/identity/api/MfaController.java`
- `src/main/java/com/ong/se/identity/api/PasswordController.java`
- `src/main/java/com/ong/se/identity/api/PermissionController.java`
- `src/main/java/com/ong/se/identity/api/RoleController.java`
- `src/main/java/com/ong/se/identity/api/UserAdministrationController.java`
- `src/main/java/com/ong/se/indicator/api/IndicatorController.java`
- `src/main/java/com/ong/se/indicator/api/RealisationController.java`
- `src/main/java/com/ong/se/indicator/api/TargetController.java`
- `src/main/java/com/ong/se/logframe/api/LogframeAssumptionController.java`
- `src/main/java/com/ong/se/logframe/api/LogframeController.java`
- `src/main/java/com/ong/se/logframe/api/LogframeResultController.java`
- `src/main/java/com/ong/se/logframe/api/ProjectLogframeController.java`
- `src/main/java/com/ong/se/project/api/ActivityController.java`
- `src/main/java/com/ong/se/project/api/BudgetController.java`
- `src/main/java/com/ong/se/project/api/ComponentController.java`
- `src/main/java/com/ong/se/project/api/DonorController.java`
- `src/main/java/com/ong/se/project/api/ObjectiveController.java`
- `src/main/java/com/ong/se/project/api/PartnerController.java`
- `src/main/java/com/ong/se/project/api/ProjectController.java`
- `src/main/java/com/ong/se/project/api/ProjectShareController.java`
- `src/main/java/com/ong/se/project/api/SubcomponentController.java`
- `src/main/java/com/ong/se/reference/api/ReferentialController.java`
- `src/main/java/com/ong/se/risk/api/RiskController.java`
- `src/main/java/com/ong/se/transversal/api/ExportController.java`
- `src/main/java/com/ong/se/transversal/api/NotificationController.java`
- `src/main/java/com/ong/se/transversal/api/ReportController.java`
- `src/main/java/com/ong/se/transversal/api/SettingsController.java`
- `src/main/java/com/ong/se/transversal/api/TransversalImportController.java`

### Services
- `src/main/java/com/ong/se/audit/AuditService.java`
- `src/main/java/com/ong/se/beneficiary/application/BeneficiaryService.java`
- `src/main/java/com/ong/se/beneficiary/application/ErasureService.java`
- `src/main/java/com/ong/se/collection/application/AttachmentService.java`
- `src/main/java/com/ong/se/collection/application/FormService.java`
- `src/main/java/com/ong/se/collection/application/ImportService.java`
- `src/main/java/com/ong/se/collection/application/SubmissionService.java`
- `src/main/java/com/ong/se/collection/application/SyncService.java`
- `src/main/java/com/ong/se/common/security/JwtTokenService.java`
- `src/main/java/com/ong/se/dashboard/application/DashboardService.java`
- `src/main/java/com/ong/se/document/application/DocumentService.java`
- `src/main/java/com/ong/se/document/application/LocalObjectStorageService.java`
- `src/main/java/com/ong/se/document/application/ObjectStorageService.java`
- `src/main/java/com/ong/se/evaluation/application/EvaluationExportService.java`
- `src/main/java/com/ong/se/evaluation/application/EvaluationService.java`
- `src/main/java/com/ong/se/execution/application/ExecutionService.java`
- `src/main/java/com/ong/se/execution/application/FieldMissionService.java`
- `src/main/java/com/ong/se/identity/application/ApprovalDelegationService.java`
- `src/main/java/com/ong/se/identity/application/AuthService.java`
- `src/main/java/com/ong/se/identity/application/AuthorizationVersionService.java`
- `src/main/java/com/ong/se/identity/application/CurrentUserService.java`
- `src/main/java/com/ong/se/identity/application/MfaService.java`
- `src/main/java/com/ong/se/identity/application/PasswordService.java`
- `src/main/java/com/ong/se/identity/application/PermissionCatalogService.java`
- `src/main/java/com/ong/se/identity/application/RoleAdministrationService.java`
- `src/main/java/com/ong/se/identity/application/RoleAssignmentService.java`
- `src/main/java/com/ong/se/identity/application/SessionRevocationService.java`
- `src/main/java/com/ong/se/identity/application/TotpService.java`
- `src/main/java/com/ong/se/identity/application/UserAdministrationService.java`
- `src/main/java/com/ong/se/identity/application/UserAuthorizationService.java`
- `src/main/java/com/ong/se/identity/infrastructure/bootstrap/BootstrapAdminService.java`
- `src/main/java/com/ong/se/indicator/application/IndicatorService.java`
- `src/main/java/com/ong/se/logframe/application/LogframeService.java`
- `src/main/java/com/ong/se/project/application/BudgetService.java`
- `src/main/java/com/ong/se/project/application/DonorService.java`
- `src/main/java/com/ong/se/project/application/PartnerService.java`
- `src/main/java/com/ong/se/project/application/ProjectService.java`
- `src/main/java/com/ong/se/project/application/ProjectShareService.java`
- `src/main/java/com/ong/se/reference/application/ReferentialCommandService.java`
- `src/main/java/com/ong/se/reference/application/ReferentialQueryService.java`
- `src/main/java/com/ong/se/risk/application/RiskService.java`
- `src/main/java/com/ong/se/transversal/application/TransversalService.java`

## 3. Inventaire endpoints (scan source)

| M?thode | Chemin | Permission | Contr?leur | Handler |
|---|---|---|---|---|
| POST | `/api/v1/activities` | `` | `ActivityController.java` | `create` |
| GET | `/api/v1/activities/overdue` | `` | `ExecutionController.java` | `overdue` |
| GET | `/api/v1/activities/{activityId}` | `` | `ActivityController.java` | `get` |
| PATCH | `/api/v1/activities/{activityId}` | `project:read` | `ActivityController.java` | `update` |
| GET | `/api/v1/activities/{activityId}/assignments` | `` | `ActivityController.java` | `listAssignments` |
| POST | `/api/v1/activities/{activityId}/assignments` | `` | `ActivityController.java` | `assign` |
| DELETE | `/api/v1/activities/{activityId}/assignments/{assignmentId}` | `project:read` | `ActivityController.java` | `removeAssignment` |
| POST | `/api/v1/activities/{activityId}/cancel` | `` | `ActivityController.java` | `cancel` |
| POST | `/api/v1/activities/{activityId}/complete` | `` | `ActivityController.java` | `complete` |
| GET | `/api/v1/activities/{activityId}/milestones` | `` | `ActivityController.java` | `listMilestones` |
| POST | `/api/v1/activities/{activityId}/milestones` | `project:read` | `ActivityController.java` | `createMilestone` |
| DELETE | `/api/v1/activities/{activityId}/milestones/{milestoneId}` | `` | `ActivityController.java` | `deleteMilestone` |
| PATCH | `/api/v1/activities/{activityId}/milestones/{milestoneId}` | `` | `ActivityController.java` | `updateMilestone` |
| POST | `/api/v1/activities/{activityId}/milestones/{milestoneId}/complete` | `` | `ActivityController.java` | `completeMilestone` |
| GET | `/api/v1/activities/{activityId}/progress` | `` | `ExecutionController.java` | `progressHistory` |
| POST | `/api/v1/activities/{activityId}/progress` | `` | `ExecutionController.java` | `createProgress` |
| GET | `/api/v1/activities/{activityId}/timeline` | `` | `ExecutionController.java` | `timeline` |
| DELETE | `/api/v1/assumptions/{id}` | `` | `LogframeAssumptionController.java` | `delete` |
| PATCH | `/api/v1/assumptions/{id}` | `` | `LogframeAssumptionController.java` | `update` |
| POST | `/api/v1/attachments/upload` | `` | `AttachmentController.java` | `upload` |
| POST | `/api/v1/attachments/upload-init` | `` | `AttachmentController.java` | `init` |
| DELETE | `/api/v1/attachments/{attachmentId}` | `` | `AttachmentController.java` | `delete` |
| GET | `/api/v1/attachments/{attachmentId}` | `` | `AttachmentController.java` | `get` |
| PUT | `/api/v1/attachments/{attachmentId}/chunks/{chunkNo}` | `` | `AttachmentController.java` | `chunk` |
| POST | `/api/v1/attachments/{attachmentId}/complete` | `` | `AttachmentController.java` | `complete` |
| GET | `/api/v1/attachments/{attachmentId}/download` | `attachment:read` | `AttachmentController.java` | `download` |
| POST | `/api/v1/auth/mfa/disable` | `` | `MfaController.java` | `disable` |
| POST | `/api/v1/auth/mfa/enroll` | `` | `MfaController.java` | `enroll` |
| GET | `/api/v1/auth/mfa/status` | `` | `MfaController.java` | `status` |
| POST | `/api/v1/auth/mfa/verify` | `` | `MfaController.java` | `verify` |
| POST | `/api/v1/auth/sessions/revoke-all` | `` | `AuthController.java` | `revokeAll` |
| POST | `/api/v1/beneficiaries` | `` | `BeneficiaryController.java` | `createBeneficiary` |
| POST | `/api/v1/beneficiaries/duplicate-check` | `` | `BeneficiaryController.java` | `duplicateCheck` |
| GET | `/api/v1/beneficiaries/duplicates` | `` | `BeneficiaryController.java` | `duplicates` |
| POST | `/api/v1/beneficiaries/duplicates/signal` | `` | `BeneficiaryController.java` | `signalDuplicate` |
| GET | `/api/v1/beneficiaries/duplicates/{caseId}` | `` | `BeneficiaryController.java` | `getDuplicateCase` |
| PATCH | `/api/v1/beneficiaries/{beneficiaryId}` | `` | `BeneficiaryController.java` | `updateBeneficiary` |
| GET | `/api/v1/beneficiaries/{beneficiaryId}/history` | `` | `BeneficiaryController.java` | `beneficiaryHistory` |
| GET | `/api/v1/beneficiaries/{beneficiaryId}/projects` | `` | `BeneficiaryController.java` | `listBeneficiaryProjects` |
| POST | `/api/v1/beneficiaries/{beneficiaryId}/projects` | `` | `BeneficiaryController.java` | `enrollProject` |
| DELETE | `/api/v1/beneficiaries/{beneficiaryId}/projects/{enrollmentId}` | `` | `BeneficiaryController.java` | `exitEnrollment` |
| PATCH | `/api/v1/beneficiaries/{beneficiaryId}/projects/{enrollmentId}` | `` | `BeneficiaryController.java` | `updateEnrollment` |
| PATCH | `/api/v1/beneficiaries/{beneficiaryId}/status` | `` | `BeneficiaryController.java` | `updateBeneficiaryStatus` |
| GET | `/api/v1/beneficiaries/{beneficiaryId}/timeline` | `` | `BeneficiaryController.java` | `beneficiaryTimeline` |
| PATCH | `/api/v1/components/{componentId}` | `` | `ComponentController.java` | `update` |
| GET | `/api/v1/components/{componentId}/subcomponents` | `` | `ComponentController.java` | `listSubcomponents` |
| POST | `/api/v1/components/{componentId}/subcomponents` | `` | `ComponentController.java` | `createSubcomponent` |
| GET | `/api/v1/corrective-actions` | `` | `CorrectiveActionController.java` | `list` |
| POST | `/api/v1/corrective-actions` | `` | `CorrectiveActionController.java` | `create` |
| GET | `/api/v1/corrective-actions/{id}` | `` | `CorrectiveActionController.java` | `get` |
| PATCH | `/api/v1/corrective-actions/{id}` | `` | `CorrectiveActionController.java` | `update` |
| POST | `/api/v1/corrective-actions/{id}/assign` | `` | `CorrectiveActionController.java` | `assign` |
| POST | `/api/v1/corrective-actions/{id}/cancel` | `` | `CorrectiveActionController.java` | `cancel` |
| POST | `/api/v1/corrective-actions/{id}/close` | `` | `CorrectiveActionController.java` | `close` |
| POST | `/api/v1/corrective-actions/{id}/update-progress` | `` | `CorrectiveActionController.java` | `updateProgress` |
| POST | `/api/v1/corrective-actions/{id}/verify` | `` | `CorrectiveActionController.java` | `verify` |
| GET | `/api/v1/dashboards/activities` | `dashboard:indicator:read` | `DashboardController.java` | `activities` |
| GET | `/api/v1/dashboards/beneficiaries` | `dashboard:activity:read` | `DashboardController.java` | `beneficiaries` |
| GET | `/api/v1/dashboards/breakdown` | `dashboard:trend:read` | `DashboardController.java` | `breakdown` |
| GET | `/api/v1/dashboards/budget` | `dashboard:overview:read` | `DashboardController.java` | `budget` |
| GET | `/api/v1/dashboards/evaluations` | `dashboard:risk:read` | `DashboardController.java` | `evaluations` |
| POST | `/api/v1/dashboards/export` | `` | `DashboardController.java` | `export` |
| GET | `/api/v1/dashboards/exports/{jobId}` | `` | `DashboardController.java` | `exportStatus` |
| GET | `/api/v1/dashboards/exports/{jobId}/download` | `dashboard:export:read` | `DashboardController.java` | `download` |
| GET | `/api/v1/dashboards/filters` | `dashboard:profile:read` | `DashboardController.java` | `filters` |
| GET | `/api/v1/dashboards/geography` | `dashboard:evaluation:read` | `DashboardController.java` | `geography` |
| GET | `/api/v1/dashboards/indicators` | `` | `DashboardController.java` | `indicators` |
| GET | `/api/v1/dashboards/me` | `` | `DashboardController.java` | `me` |
| GET | `/api/v1/dashboards/overview` | `` | `DashboardController.java` | `overview` |
| GET | `/api/v1/dashboards/periods` | `dashboard:geography:read` | `DashboardController.java` | `periods` |
| GET | `/api/v1/dashboards/portfolio` | `dashboard:overview:read` | `DashboardController.java` | `portfolio` |
| GET | `/api/v1/dashboards/projects/{projectId}` | `dashboard:portfolio:read` | `DashboardController.java` | `project` |
| GET | `/api/v1/dashboards/risks` | `` | `DashboardController.java` | `risks` |
| GET | `/api/v1/dashboards/series` | `dashboard:overview:read` | `DashboardController.java` | `series` |
| GET | `/api/v1/dashboards/trends` | `dashboard:budget:read` | `DashboardController.java` | `trends` |
| GET | `/api/v1/dashboards/zones` | `dashboard:geography:read` | `DashboardController.java` | `zones` |
| POST | `/api/v1/delegations` | `` | `ApprovalDelegationController.java` | `create` |
| GET | `/api/v1/delegations/mine` | `` | `ApprovalDelegationController.java` | `mine` |
| DELETE | `/api/v1/delegations/{delegationId}` | `` | `ApprovalDelegationController.java` | `revoke` |
| GET | `/api/v1/documents` | `` | `DocumentController.java` | `list` |
| POST | `/api/v1/documents` | `` | `DocumentController.java` | `create` |
| GET | `/api/v1/documents/download` | `` | `DocumentController.java` | `downloadByToken` |
| GET | `/api/v1/documents/search` | `` | `DocumentController.java` | `search` |
| POST | `/api/v1/documents/upload-init` | `` | `DocumentController.java` | `uploadInit` |
| DELETE | `/api/v1/documents/{documentId}` | `` | `DocumentController.java` | `delete` |
| GET | `/api/v1/documents/{documentId}` | `` | `DocumentController.java` | `get` |
| POST | `/api/v1/documents/{documentId}/archive` | `` | `DocumentController.java` | `archive` |
| PUT | `/api/v1/documents/{documentId}/content` | `` | `DocumentController.java` | `content` |
| PUT | `/api/v1/documents/{documentId}/content/append` | `` | `DocumentController.java` | `appendContent` |
| GET | `/api/v1/documents/{documentId}/download-url` | `` | `DocumentController.java` | `downloadUrl` |
| POST | `/api/v1/documents/{documentId}/finalize` | `` | `DocumentController.java` | `finalize` |
| GET | `/api/v1/documents/{documentId}/history` | `` | `DocumentController.java` | `history` |
| GET | `/api/v1/documents/{documentId}/integrity` | `` | `DocumentController.java` | `integrity` |
| PATCH | `/api/v1/documents/{documentId}/metadata` | `` | `DocumentController.java` | `metadata` |
| GET | `/api/v1/documents/{documentId}/preview` | `` | `DocumentController.java` | `preview` |
| POST | `/api/v1/documents/{documentId}/restore` | `` | `DocumentController.java` | `restore` |
| POST | `/api/v1/documents/{documentId}/upload-abort` | `` | `DocumentController.java` | `abortUpload` |
| GET | `/api/v1/documents/{documentId}/upload-status` | `` | `DocumentController.java` | `uploadStatus` |
| GET | `/api/v1/documents/{documentId}/versions` | `` | `DocumentController.java` | `versions` |
| POST | `/api/v1/documents/{documentId}/versions` | `` | `DocumentController.java` | `addVersion` |
| GET | `/api/v1/documents/{documentId}/versions/compare` | `` | `DocumentController.java` | `compareVersions` |
| GET | `/api/v1/documents/{documentId}/versions/{versionId}/download-url` | `` | `DocumentController.java` | `versionDownloadUrl` |
| GET | `/api/v1/donors` | `` | `DonorController.java` | `list` |
| POST | `/api/v1/donors` | `` | `DonorController.java` | `create` |
| GET | `/api/v1/donors/{donorId}` | `` | `DonorController.java` | `get` |
| PATCH | `/api/v1/donors/{donorId}` | `project:read` | `DonorController.java` | `update` |
| POST | `/api/v1/donors/{donorId}/archive` | `` | `DonorController.java` | `archive` |
| POST | `/api/v1/donors/{donorId}/restore` | `` | `DonorController.java` | `restore` |
| PATCH | `/api/v1/evaluation-criteria/{criterionId}` | `evaluation_criterion:read` | `EvaluationController.java` | `updateCriterion` |
| DELETE | `/api/v1/evaluation-evidence/{evidenceId}` | `evaluation_evidence:read` | `EvaluationController.java` | `deleteEvidence` |
| DELETE | `/api/v1/evaluation-findings/{findingId}` | `` | `EvaluationController.java` | `deleteFinding` |
| PATCH | `/api/v1/evaluation-findings/{findingId}` | `evaluation_finding:read` | `EvaluationController.java` | `updateFinding` |
| DELETE | `/api/v1/evaluation-methods/{methodId}` | `` | `EvaluationController.java` | `deleteMethod` |
| PATCH | `/api/v1/evaluation-methods/{methodId}` | `evaluation_method:read` | `EvaluationController.java` | `updateMethod` |
| DELETE | `/api/v1/evaluation-questions/{questionId}` | `` | `EvaluationController.java` | `deleteQuestion` |
| PATCH | `/api/v1/evaluation-questions/{questionId}` | `evaluation_question:read` | `EvaluationController.java` | `updateQuestion` |
| POST | `/api/v1/evaluation-questions/{questionId}/response` | `` | `EvaluationController.java` | `respond` |
| GET | `/api/v1/evaluations` | `` | `EvaluationController.java` | `list` |
| POST | `/api/v1/evaluations` | `` | `EvaluationController.java` | `create` |
| GET | `/api/v1/evaluations/{evaluationId}` | `` | `EvaluationController.java` | `get` |
| PATCH | `/api/v1/evaluations/{evaluationId}` | `evaluation:read` | `EvaluationController.java` | `update` |
| POST | `/api/v1/evaluations/{evaluationId}/approve` | `` | `EvaluationController.java` | `approve` |
| GET | `/api/v1/evaluations/{evaluationId}/criteria` | `` | `EvaluationController.java` | `listCriteria` |
| POST | `/api/v1/evaluations/{evaluationId}/criteria` | `` | `EvaluationController.java` | `addCriterion` |
| GET | `/api/v1/evaluations/{evaluationId}/evaluators` | `` | `EvaluationController.java` | `listEvaluators` |
| POST | `/api/v1/evaluations/{evaluationId}/evaluators` | `evaluation:read` | `EvaluationController.java` | `addEvaluator` |
| DELETE | `/api/v1/evaluations/{evaluationId}/evaluators/{evaluatorId}` | `` | `EvaluationController.java` | `removeEvaluator` |
| PATCH | `/api/v1/evaluations/{evaluationId}/evaluators/{evaluatorId}` | `` | `EvaluationController.java` | `updateEvaluator` |
| GET | `/api/v1/evaluations/{evaluationId}/export` | `` | `EvaluationController.java` | `export` |
| GET | `/api/v1/evaluations/{evaluationId}/findings` | `` | `EvaluationController.java` | `listFindings` |
| POST | `/api/v1/evaluations/{evaluationId}/findings` | `` | `EvaluationController.java` | `addFinding` |
| GET | `/api/v1/evaluations/{evaluationId}/history` | `` | `EvaluationController.java` | `history` |
| GET | `/api/v1/evaluations/{evaluationId}/methods` | `` | `EvaluationController.java` | `listMethods` |
| POST | `/api/v1/evaluations/{evaluationId}/methods` | `` | `EvaluationController.java` | `addMethod` |
| POST | `/api/v1/evaluations/{evaluationId}/publish` | `` | `EvaluationController.java` | `publish` |
| GET | `/api/v1/evaluations/{evaluationId}/questions` | `` | `EvaluationController.java` | `listQuestions` |
| POST | `/api/v1/evaluations/{evaluationId}/questions` | `` | `EvaluationController.java` | `addQuestion` |
| GET | `/api/v1/evaluations/{evaluationId}/recommendations` | `` | `EvaluationController.java` | `listRecommendations` |
| POST | `/api/v1/evaluations/{evaluationId}/recommendations` | `` | `EvaluationController.java` | `createRecommendation` |
| POST | `/api/v1/evaluations/{evaluationId}/reject` | `` | `EvaluationController.java` | `reject` |
| GET | `/api/v1/evaluations/{evaluationId}/report` | `evaluation:history:read` | `EvaluationController.java` | `report` |
| GET | `/api/v1/evaluations/{evaluationId}/report-versions` | `evaluation:read` | `EvaluationController.java` | `reportVersions` |
| POST | `/api/v1/evaluations/{evaluationId}/start` | `` | `EvaluationController.java` | `start` |
| POST | `/api/v1/evaluations/{evaluationId}/submit` | `` | `EvaluationController.java` | `submit` |
| GET | `/api/v1/exports/{jobId}` | `` | `ExportController.java` | `get` |
| POST | `/api/v1/field-missions` | `` | `FieldMissionController.java` | `create` |
| GET | `/api/v1/field-missions/{missionId}` | `field_mission:read` | `FieldMissionController.java` | `get` |
| PATCH | `/api/v1/field-missions/{missionId}` | `field_mission:read` | `FieldMissionController.java` | `update` |
| POST | `/api/v1/field-missions/{missionId}/status` | `` | `FieldMissionController.java` | `updateStatus` |
| POST | `/api/v1/field-missions/{missionId}/validate` | `` | `FieldMissionController.java` | `validate` |
| GET | `/api/v1/findings/{findingId}/evidence` | `` | `EvaluationController.java` | `listEvidence` |
| POST | `/api/v1/findings/{findingId}/evidence` | `` | `EvaluationController.java` | `addEvidence` |
| GET | `/api/v1/forms` | `` | `FormController.java` | `list` |
| POST | `/api/v1/forms` | `` | `FormController.java` | `create` |
| GET | `/api/v1/forms/{formId}` | `` | `FormController.java` | `get` |
| PATCH | `/api/v1/forms/{formId}` | `form:read` | `FormController.java` | `update` |
| POST | `/api/v1/forms/{formId}/archive` | `form:read` | `FormController.java` | `archive` |
| POST | `/api/v1/forms/{formId}/expire` | `` | `FormController.java` | `expire` |
| GET | `/api/v1/forms/{formId}/offline-package` | `form:read` | `FormController.java` | `offlinePackage` |
| POST | `/api/v1/forms/{formId}/publish` | `form:validate` | `FormController.java` | `publish` |
| POST | `/api/v1/forms/{formId}/questions` | `` | `FormController.java` | `addQuestion` |
| DELETE | `/api/v1/forms/{formId}/questions/{questionId}` | `` | `FormController.java` | `deleteQuestion` |
| PATCH | `/api/v1/forms/{formId}/questions/{questionId}` | `` | `FormController.java` | `updateQuestion` |
| POST | `/api/v1/forms/{formId}/reactivate` | `` | `FormController.java` | `reactivate` |
| GET | `/api/v1/forms/{formId}/status` | `` | `FormController.java` | `status` |
| POST | `/api/v1/forms/{formId}/validate` | `` | `FormController.java` | `validate` |
| GET | `/api/v1/forms/{formId}/versions` | `form:publish` | `FormController.java` | `versions` |
| GET | `/api/v1/health` | `` | `HealthController.java` | `health` |
| POST | `/api/v1/households` | `` | `BeneficiaryController.java` | `createHousehold` |
| PATCH | `/api/v1/households/{householdId}` | `` | `BeneficiaryController.java` | `updateHousehold` |
| GET | `/api/v1/households/{householdId}/history` | `` | `BeneficiaryController.java` | `householdHistory` |
| GET | `/api/v1/households/{householdId}/lineage` | `` | `BeneficiaryController.java` | `householdLineage` |
| GET | `/api/v1/households/{householdId}/members` | `` | `BeneficiaryController.java` | `householdMembers` |
| POST | `/api/v1/households/{householdId}/members` | `` | `BeneficiaryController.java` | `addMember` |
| DELETE | `/api/v1/households/{householdId}/members/{memberId}` | `` | `BeneficiaryController.java` | `closeMember` |
| POST | `/api/v1/households/{householdId}/split` | `` | `BeneficiaryController.java` | `splitHousehold` |
| PATCH | `/api/v1/households/{householdId}/status` | `` | `BeneficiaryController.java` | `updateHouseholdStatus` |
| GET | `/api/v1/households/{householdId}/timeline` | `` | `BeneficiaryController.java` | `householdTimeline` |
| POST | `/api/v1/households/{householdId}/transfer-member` | `` | `BeneficiaryController.java` | `transferMember` |
| POST | `/api/v1/imports/beneficiaries` | `` | `TransversalImportController.java` | `importBeneficiaries` |
| POST | `/api/v1/imports/collections` | `` | `ImportController.java` | `importCollections` |
| GET | `/api/v1/imports/collections/{jobId}` | `` | `ImportController.java` | `get` |
| POST | `/api/v1/imports/communes` | `reference:manage` | `TransversalImportController.java` | `importCommunes` |
| POST | `/api/v1/imports/departments` | `reference:manage` | `TransversalImportController.java` | `importDepartments` |
| POST | `/api/v1/imports/indicators` | `` | `TransversalImportController.java` | `importIndicators` |
| POST | `/api/v1/imports/projects` | `` | `TransversalImportController.java` | `importProjects` |
| POST | `/api/v1/imports/regions` | `` | `TransversalImportController.java` | `importRegions` |
| POST | `/api/v1/imports/villages` | `reference:manage` | `TransversalImportController.java` | `importVillages` |
| GET | `/api/v1/imports/{jobId}` | `reference:manage` | `TransversalImportController.java` | `get` |
| POST | `/api/v1/imports/{jobId}/cancel` | `` | `TransversalImportController.java` | `cancel` |
| GET | `/api/v1/imports/{jobId}/errors` | `` | `TransversalImportController.java` | `errors` |
| GET | `/api/v1/indicators` | `` | `IndicatorController.java` | `list` |
| POST | `/api/v1/indicators` | `` | `IndicatorController.java` | `create` |
| GET | `/api/v1/indicators/statistics` | `` | `IndicatorController.java` | `aggregateStatistics` |
| GET | `/api/v1/indicators/{indicatorId}` | `` | `IndicatorController.java` | `get` |
| PATCH | `/api/v1/indicators/{indicatorId}` | `indicator:read` | `IndicatorController.java` | `update` |
| GET | `/api/v1/indicators/{indicatorId}/disaggregations` | `` | `IndicatorController.java` | `listDisaggregations` |
| POST | `/api/v1/indicators/{indicatorId}/disaggregations` | `indicator:read` | `IndicatorController.java` | `addDisaggregation` |
| DELETE | `/api/v1/indicators/{indicatorId}/disaggregations/{disaggregationId}` | `` | `IndicatorController.java` | `deleteDisaggregation` |
| PATCH | `/api/v1/indicators/{indicatorId}/disaggregations/{disaggregationId}` | `` | `IndicatorController.java` | `updateDisaggregation` |
| GET | `/api/v1/indicators/{indicatorId}/export` | `indicator:read` | `IndicatorController.java` | `export` |
| GET | `/api/v1/indicators/{indicatorId}/history` | `` | `IndicatorController.java` | `history` |
| GET | `/api/v1/indicators/{indicatorId}/performance` | `` | `IndicatorController.java` | `performance` |
| GET | `/api/v1/indicators/{indicatorId}/realisations` | `` | `IndicatorController.java` | `listRealisations` |
| POST | `/api/v1/indicators/{indicatorId}/realisations` | `` | `IndicatorController.java` | `createRealisation` |
| POST | `/api/v1/indicators/{indicatorId}/recalculate` | `` | `IndicatorController.java` | `recalculate` |
| GET | `/api/v1/indicators/{indicatorId}/results` | `indicator:read` | `IndicatorController.java` | `results` |
| GET | `/api/v1/indicators/{indicatorId}/statistics` | `` | `IndicatorController.java` | `statistics` |
| GET | `/api/v1/indicators/{indicatorId}/targets` | `` | `IndicatorController.java` | `listTargets` |
| POST | `/api/v1/indicators/{indicatorId}/targets` | `indicator:read` | `IndicatorController.java` | `createTarget` |
| GET | `/api/v1/interventions` | `` | `BeneficiaryController.java` | `listInterventions` |
| POST | `/api/v1/interventions` | `` | `BeneficiaryController.java` | `createIntervention` |
| GET | `/api/v1/interventions/{interventionId}` | `` | `BeneficiaryController.java` | `getIntervention` |
| PATCH | `/api/v1/interventions/{interventionId}` | `intervention:read` | `BeneficiaryController.java` | `updateIntervention` |
| GET | `/api/v1/interventions/{interventionId}/history` | `` | `BeneficiaryController.java` | `interventionHistory` |
| POST | `/api/v1/interventions/{interventionId}/reject` | `` | `BeneficiaryController.java` | `rejectIntervention` |
| POST | `/api/v1/interventions/{interventionId}/submit` | `` | `BeneficiaryController.java` | `submitIntervention` |
| POST | `/api/v1/interventions/{interventionId}/validate` | `` | `BeneficiaryController.java` | `validateIntervention` |
| GET | `/api/v1/logframes/{logframeId}` | `` | `LogframeController.java` | `get` |
| PATCH | `/api/v1/logframes/{logframeId}` | `logframe:read` | `LogframeController.java` | `update` |
| GET | `/api/v1/logframes/{logframeId}/diagram` | `` | `LogframeController.java` | `diagram` |
| GET | `/api/v1/logframes/{logframeId}/export` | `logframe:read` | `LogframeController.java` | `export` |
| GET | `/api/v1/logframes/{logframeId}/history` | `logframe:read` | `LogframeController.java` | `history` |
| POST | `/api/v1/logframes/{logframeId}/publish` | `` | `LogframeController.java` | `publish` |
| POST | `/api/v1/logframes/{logframeId}/reject` | `` | `LogframeController.java` | `reject` |
| POST | `/api/v1/logframes/{logframeId}/results` | `` | `LogframeController.java` | `addResult` |
| POST | `/api/v1/logframes/{logframeId}/return` | `` | `LogframeController.java` | `returnForCorrection` |
| POST | `/api/v1/logframes/{logframeId}/submit` | `logframe:read` | `LogframeController.java` | `submit` |
| GET | `/api/v1/logframes/{logframeId}/theory-of-change` | `logframe:read` | `LogframeController.java` | `theoryOfChange` |
| POST | `/api/v1/logframes/{logframeId}/validate` | `` | `LogframeController.java` | `validate` |
| GET | `/api/v1/logframes/{logframeId}/versions` | `` | `LogframeController.java` | `versions` |
| POST | `/api/v1/logframes/{logframeId}/versions` | `` | `LogframeController.java` | `createVersion` |
| PATCH | `/api/v1/mitigations/{mitigationId}` | `risk:read` | `RiskController.java` | `updateMitigation` |
| POST | `/api/v1/mitigations/{mitigationId}/progress` | `` | `RiskController.java` | `progressMitigation` |
| POST | `/api/v1/mitigations/{mitigationId}/verify` | `` | `RiskController.java` | `verifyMitigation` |
| GET | `/api/v1/notifications/preferences` | `` | `NotificationController.java` | `get` |
| PUT | `/api/v1/notifications/preferences` | `` | `NotificationController.java` | `put` |
| PATCH | `/api/v1/objectives/{objectiveId}` | `` | `ObjectiveController.java` | `update` |
| GET | `/api/v1/partners` | `` | `PartnerController.java` | `list` |
| POST | `/api/v1/partners` | `` | `PartnerController.java` | `create` |
| GET | `/api/v1/partners/{partnerId}` | `` | `PartnerController.java` | `get` |
| PATCH | `/api/v1/partners/{partnerId}` | `project:read` | `PartnerController.java` | `update` |
| POST | `/api/v1/partners/{partnerId}/archive` | `` | `PartnerController.java` | `archive` |
| POST | `/api/v1/partners/{partnerId}/restore` | `` | `PartnerController.java` | `restore` |
| GET | `/api/v1/privacy/erasure-requests` | `` | `ErasureController.java` | `list` |
| POST | `/api/v1/privacy/erasure-requests` | `user:manage` | `ErasureController.java` | `create` |
| POST | `/api/v1/privacy/erasure-requests/{id}/approve` | `` | `ErasureController.java` | `approve` |
| POST | `/api/v1/privacy/erasure-requests/{id}/execute` | `` | `ErasureController.java` | `execute` |
| PATCH | `/api/v1/progress/{progressId}` | `` | `ExecutionController.java` | `updateProgress` |
| POST | `/api/v1/progress/{progressId}/corrective` | `` | `ExecutionController.java` | `createCorrectiveProgress` |
| POST | `/api/v1/progress/{progressId}/reject` | `` | `ExecutionController.java` | `rejectProgress` |
| POST | `/api/v1/progress/{progressId}/submit` | `` | `ExecutionController.java` | `submitProgress` |
| POST | `/api/v1/progress/{progressId}/validate` | `` | `ExecutionController.java` | `validateProgress` |
| GET | `/api/v1/projects` | `` | `ProjectController.java` | `list` |
| POST | `/api/v1/projects` | `` | `ProjectController.java` | `create` |
| GET | `/api/v1/projects/{projectId}` | `` | `ProjectController.java` | `get` |
| PATCH | `/api/v1/projects/{projectId}` | `` | `ProjectController.java` | `update` |
| GET | `/api/v1/projects/{projectId}/activities` | `` | `ProjectController.java` | `listActivities` |
| POST | `/api/v1/projects/{projectId}/approve` | `` | `ProjectController.java` | `approve` |
| GET | `/api/v1/projects/{projectId}/budget-lines` | `` | `BudgetController.java` | `list` |
| POST | `/api/v1/projects/{projectId}/budget-lines` | `` | `BudgetController.java` | `create` |
| PATCH | `/api/v1/projects/{projectId}/budget-lines/{lineId}` | `` | `BudgetController.java` | `update` |
| GET | `/api/v1/projects/{projectId}/calendar` | `` | `ProjectController.java` | `getCalendar` |
| PUT | `/api/v1/projects/{projectId}/calendar` | `project:read` | `ProjectController.java` | `replaceCalendar` |
| POST | `/api/v1/projects/{projectId}/close` | `` | `ProjectController.java` | `close` |
| GET | `/api/v1/projects/{projectId}/components` | `` | `ProjectController.java` | `listComponents` |
| POST | `/api/v1/projects/{projectId}/components` | `project:read` | `ProjectController.java` | `createComponent` |
| GET | `/api/v1/projects/{projectId}/documents` | `project:read` | `ProjectController.java` | `documents` |
| GET | `/api/v1/projects/{projectId}/execution` | `` | `ExecutionController.java` | `execution` |
| GET | `/api/v1/projects/{projectId}/execution/variance` | `` | `ExecutionController.java` | `variance` |
| GET | `/api/v1/projects/{projectId}/field-missions` | `` | `FieldMissionController.java` | `listByProject` |
| GET | `/api/v1/projects/{projectId}/history` | `` | `ProjectController.java` | `history` |
| GET | `/api/v1/projects/{projectId}/logframes` | `` | `ProjectLogframeController.java` | `list` |
| POST | `/api/v1/projects/{projectId}/logframes` | `logframe:read` | `ProjectLogframeController.java` | `create` |
| GET | `/api/v1/projects/{projectId}/objectives` | `` | `ProjectController.java` | `listObjectives` |
| POST | `/api/v1/projects/{projectId}/objectives` | `project:read` | `ProjectController.java` | `createObjective` |
| GET | `/api/v1/projects/{projectId}/partners` | `` | `PartnerController.java` | `listProjectPartners` |
| POST | `/api/v1/projects/{projectId}/partners` | `` | `PartnerController.java` | `addProjectPartner` |
| PUT | `/api/v1/projects/{projectId}/partners` | `project:read` | `PartnerController.java` | `replaceProjectPartners` |
| DELETE | `/api/v1/projects/{projectId}/partners/{partnerId}` | `` | `PartnerController.java` | `removeProjectPartner` |
| PATCH | `/api/v1/projects/{projectId}/progress-method` | `` | `ProjectController.java` | `updateProgressMethod` |
| POST | `/api/v1/projects/{projectId}/reject` | `` | `ProjectController.java` | `reject` |
| POST | `/api/v1/projects/{projectId}/resume` | `` | `ProjectController.java` | `resume` |
| POST | `/api/v1/projects/{projectId}/return` | `` | `ProjectController.java` | `returnForCorrection` |
| GET | `/api/v1/projects/{projectId}/shares` | `` | `ProjectShareController.java` | `list` |
| POST | `/api/v1/projects/{projectId}/shares` | `` | `ProjectShareController.java` | `create` |
| DELETE | `/api/v1/projects/{projectId}/shares/{shareId}` | `` | `ProjectShareController.java` | `revoke` |
| POST | `/api/v1/projects/{projectId}/start` | `` | `ProjectController.java` | `start` |
| POST | `/api/v1/projects/{projectId}/submit` | `` | `ProjectController.java` | `submit` |
| GET | `/api/v1/projects/{projectId}/summary` | `` | `ProjectController.java` | `summary` |
| POST | `/api/v1/projects/{projectId}/suspend` | `` | `ProjectController.java` | `suspend` |
| GET | `/api/v1/projects/{projectId}/team` | `` | `ProjectController.java` | `listTeam` |
| POST | `/api/v1/projects/{projectId}/team` | `project:read` | `ProjectController.java` | `assignTeam` |
| DELETE | `/api/v1/projects/{projectId}/team/{assignmentId}` | `` | `ProjectController.java` | `removeTeam` |
| GET | `/api/v1/projects/{projectId}/zones` | `` | `ProjectController.java` | `listZones` |
| PUT | `/api/v1/projects/{projectId}/zones` | `project:read` | `ProjectController.java` | `replaceZones` |
| GET | `/api/v1/realisations/{realisationId}` | `` | `RealisationController.java` | `get` |
| PATCH | `/api/v1/realisations/{realisationId}` | `indicator:read` | `RealisationController.java` | `update` |
| POST | `/api/v1/realisations/{realisationId}/reject` | `` | `RealisationController.java` | `reject` |
| POST | `/api/v1/realisations/{realisationId}/validate` | `` | `RealisationController.java` | `validate` |
| GET | `/api/v1/recommendations` | `` | `EvaluationController.java` | `listRecommendationsTransversal` |
| GET | `/api/v1/recommendations/summary` | `` | `EvaluationController.java` | `recommendationSummary` |
| GET | `/api/v1/recommendations/{recommendationId}` | `` | `EvaluationController.java` | `getRecommendation` |
| PATCH | `/api/v1/recommendations/{recommendationId}` | `recommendation:read` | `EvaluationController.java` | `updateRecommendation` |
| POST | `/api/v1/recommendations/{recommendationId}/assign` | `` | `EvaluationController.java` | `assignRecommendation` |
| POST | `/api/v1/recommendations/{recommendationId}/cancel` | `` | `EvaluationController.java` | `cancelRecommendation` |
| POST | `/api/v1/recommendations/{recommendationId}/close` | `` | `EvaluationController.java` | `closeRecommendation` |
| POST | `/api/v1/recommendations/{recommendationId}/implement` | `` | `EvaluationController.java` | `implementRecommendation` |
| POST | `/api/v1/recommendations/{recommendationId}/progress` | `` | `EvaluationController.java` | `progressRecommendation` |
| GET | `/api/v1/recommendations/{recommendationId}/updates` | `` | `EvaluationController.java` | `recommendationUpdates` |
| POST | `/api/v1/recommendations/{recommendationId}/verify` | `` | `EvaluationController.java` | `verifyRecommendation` |
| GET | `/api/v1/referentials/communes` | `` | `ReferentialController.java` | `listCommunes` |
| POST | `/api/v1/referentials/communes` | `` | `ReferentialController.java` | `createCommune` |
| GET | `/api/v1/referentials/communes/{communeId}` | `` | `ReferentialController.java` | `getCommune` |
| PATCH | `/api/v1/referentials/communes/{communeId}` | `` | `ReferentialController.java` | `updateCommune` |
| GET | `/api/v1/referentials/departments` | `` | `ReferentialController.java` | `listDepartments` |
| POST | `/api/v1/referentials/departments` | `` | `ReferentialController.java` | `createDepartment` |
| GET | `/api/v1/referentials/departments/{departmentId}` | `` | `ReferentialController.java` | `getDepartment` |
| PATCH | `/api/v1/referentials/departments/{departmentId}` | `` | `ReferentialController.java` | `updateDepartment` |
| GET | `/api/v1/referentials/regions` | `` | `ReferentialController.java` | `listRegions` |
| POST | `/api/v1/referentials/regions` | `` | `ReferentialController.java` | `createRegion` |
| GET | `/api/v1/referentials/regions/{regionId}` | `` | `ReferentialController.java` | `getRegion` |
| PATCH | `/api/v1/referentials/regions/{regionId}` | `` | `ReferentialController.java` | `updateRegion` |
| GET | `/api/v1/referentials/villages` | `` | `ReferentialController.java` | `listVillages` |
| POST | `/api/v1/referentials/villages` | `` | `ReferentialController.java` | `createVillage` |
| GET | `/api/v1/referentials/villages/{villageId}` | `` | `ReferentialController.java` | `getVillage` |
| PATCH | `/api/v1/referentials/villages/{villageId}` | `` | `ReferentialController.java` | `updateVillage` |
| GET | `/api/v1/reports` | `` | `ReportController.java` | `list` |
| POST | `/api/v1/reports/generate` | `` | `ReportController.java` | `generate` |
| GET | `/api/v1/reports/{reportId}` | `` | `ReportController.java` | `get` |
| POST | `/api/v1/reports/{reportId}/approve` | `` | `ReportController.java` | `approve` |
| POST | `/api/v1/reports/{reportId}/cancel` | `` | `ReportController.java` | `cancel` |
| GET | `/api/v1/reports/{reportId}/download` | `` | `ReportController.java` | `download` |
| POST | `/api/v1/reports/{reportId}/publish` | `` | `ReportController.java` | `publish` |
| POST | `/api/v1/reports/{reportId}/reject` | `` | `ReportController.java` | `reject` |
| GET | `/api/v1/reports/{reportId}/shares` | `` | `ReportController.java` | `listShares` |
| POST | `/api/v1/reports/{reportId}/shares` | `` | `ReportController.java` | `share` |
| GET | `/api/v1/reports/{reportId}/shares/audit` | `` | `ReportController.java` | `shareAudit` |
| POST | `/api/v1/reports/{reportId}/shares/{shareId}/revoke` | `` | `ReportController.java` | `revokeShare` |
| POST | `/api/v1/reports/{reportId}/submit` | `` | `ReportController.java` | `submit` |
| DELETE | `/api/v1/results/{resultId}` | `` | `LogframeResultController.java` | `delete` |
| GET | `/api/v1/results/{resultId}` | `` | `LogframeResultController.java` | `get` |
| PATCH | `/api/v1/results/{resultId}` | `logframe:read` | `LogframeResultController.java` | `update` |
| POST | `/api/v1/results/{resultId}/activities` | `` | `LogframeResultController.java` | `linkActivities` |
| DELETE | `/api/v1/results/{resultId}/activities/{activityId}` | `` | `LogframeResultController.java` | `unlinkActivity` |
| GET | `/api/v1/results/{resultId}/assumptions` | `` | `LogframeResultController.java` | `listAssumptions` |
| POST | `/api/v1/results/{resultId}/assumptions` | `` | `LogframeResultController.java` | `addAssumption` |
| DELETE | `/api/v1/results/{resultId}/assumptions/{assumptionId}` | `logframe:read` | `LogframeResultController.java` | `deleteAssumption` |
| POST | `/api/v1/results/{resultId}/indicators` | `` | `LogframeResultController.java` | `linkIndicators` |
| DELETE | `/api/v1/results/{resultId}/indicators/{indicatorId}` | `` | `LogframeResultController.java` | `unlinkIndicator` |
| POST | `/api/v1/results/{resultId}/objectives` | `` | `LogframeResultController.java` | `linkObjectives` |
| DELETE | `/api/v1/results/{resultId}/objectives/{objectiveId}` | `` | `LogframeResultController.java` | `unlinkObjective` |
| POST | `/api/v1/results/{resultId}/risks` | `` | `LogframeResultController.java` | `linkRisks` |
| DELETE | `/api/v1/results/{resultId}/risks/{riskId}` | `` | `LogframeResultController.java` | `unlinkRisk` |
| GET | `/api/v1/risks` | `` | `RiskController.java` | `list` |
| POST | `/api/v1/risks` | `` | `RiskController.java` | `create` |
| GET | `/api/v1/risks/heatmap` | `` | `RiskController.java` | `heatmap` |
| GET | `/api/v1/risks/{riskId}` | `` | `RiskController.java` | `get` |
| PATCH | `/api/v1/risks/{riskId}` | `risk:read` | `RiskController.java` | `update` |
| GET | `/api/v1/risks/{riskId}/assessments` | `` | `RiskController.java` | `listAssessments` |
| POST | `/api/v1/risks/{riskId}/assessments` | `risk:history:read` | `RiskController.java` | `addAssessment` |
| POST | `/api/v1/risks/{riskId}/close` | `` | `RiskController.java` | `close` |
| GET | `/api/v1/risks/{riskId}/history` | `` | `RiskController.java` | `history` |
| POST | `/api/v1/risks/{riskId}/link-corrective-action` | `` | `RiskController.java` | `linkCorrectiveAction` |
| GET | `/api/v1/risks/{riskId}/mitigations` | `` | `RiskController.java` | `listMitigations` |
| POST | `/api/v1/risks/{riskId}/mitigations` | `risk:read` | `RiskController.java` | `addMitigation` |
| POST | `/api/v1/risks/{riskId}/reopen` | `` | `RiskController.java` | `reopen` |
| GET | `/api/v1/risks/{riskId}/residual` | `` | `RiskController.java` | `getResidual` |
| POST | `/api/v1/risks/{riskId}/residual` | `risk:read` | `RiskController.java` | `addResidual` |
| GET | `/api/v1/settings` | `` | `SettingsController.java` | `getSettings` |
| PATCH | `/api/v1/settings` | `` | `SettingsController.java` | `patchSettings` |
| GET | `/api/v1/settings/risk-matrix` | `` | `SettingsController.java` | `getRiskMatrix` |
| PUT | `/api/v1/settings/risk-matrix` | `` | `SettingsController.java` | `putRiskMatrix` |
| PATCH | `/api/v1/subcomponents/{id}` | `` | `SubcomponentController.java` | `update` |
| GET | `/api/v1/submissions` | `` | `SubmissionController.java` | `list` |
| POST | `/api/v1/submissions` | `` | `SubmissionController.java` | `create` |
| GET | `/api/v1/submissions/{submissionId}` | `` | `SubmissionController.java` | `get` |
| GET | `/api/v1/submissions/{submissionId}/attachments` | `submission:read` | `SubmissionController.java` | `attachments` |
| POST | `/api/v1/submissions/{submissionId}/corrections` | `` | `SubmissionController.java` | `correct` |
| PATCH | `/api/v1/submissions/{submissionId}/draft` | `submission:read` | `SubmissionController.java` | `patchDraft` |
| GET | `/api/v1/submissions/{submissionId}/history` | `` | `SubmissionController.java` | `history` |
| POST | `/api/v1/submissions/{submissionId}/reject` | `` | `SubmissionController.java` | `reject` |
| POST | `/api/v1/submissions/{submissionId}/request-correction` | `` | `SubmissionController.java` | `requestCorrection` |
| POST | `/api/v1/submissions/{submissionId}/submit` | `` | `SubmissionController.java` | `submit` |
| POST | `/api/v1/submissions/{submissionId}/validate` | `` | `SubmissionController.java` | `validateFinal` |
| POST | `/api/v1/submissions/{submissionId}/validate-supervisor` | `submission:submit` | `SubmissionController.java` | `validateSupervisor` |
| POST | `/api/v1/sync/batch` | `` | `SyncController.java` | `batch` |
| GET | `/api/v1/sync/status` | `` | `SyncController.java` | `status` |
| DELETE | `/api/v1/targets/{targetId}` | `` | `TargetController.java` | `deactivate` |
| PATCH | `/api/v1/targets/{targetId}` | `` | `TargetController.java` | `update` |

## 4. Coh?rence intermodules (?tat factuel)

| Relation | ?tat | Preuve / note |
|---|---|---|
| M0 -> tous | Partiel/OK | RBAC/ScopeGuard/organisation pr?sents sur modules principaux; V52 applique ADMIN technique; certains contr?les restent applicatifs. |
| M1 -> M2/M3/M4/M5/M6/M7/M8/M9/M10 | OK (structurel) | Projet (`projects`) r?f?renc? par activit?s/indicateurs/formulaires/?valuations/risques/b?n?ficiaires/documents/rapports. |
| M2 -> M3/M5 | OK | R?sultats/logframe li?s aux indicateurs/activit?s; suivi ex?cution pr?sent. |
| M3 -> M4/M5/M6 | OK | Indicateurs/r?alisations alimentent collecte/suivi/dashboards. |
| M4 -> M8/M10 | OK | Collecte supporte b?n?ficiaire/pi?ces jointes; pi?ces jointes M10 r?elles (storage, SHA-256). |
| M5 -> M6/M7/M9 | Partiel | Activit?s/missions suivies; liens recommandations/risques existent mais certaines r?f?rences restent souples (pas de FK dure partout). |
| M7 -> M10/M11 | OK/Partiel | ?valuations utilisent documents/preuves (UUID) et rapports/exports via M11; preuve documentaire non FK dure. |
| M8 -> M6/M10 | OK | B?n?ficiaires/m?nages/interventions alimentent dashboards; documents li?s possibles. |
| M9 -> M6/M11 | OK | Risques expos?s en dashboard/rapport risque; matrice risque configurable M11 (risk-matrix). |
| M10 -> modules documents | OK | Service documentaire partag? (upload/version/download/preview/archive) avec contr?le p?rim?tre/confidentialit?. |
| M11 -> transversaux | Partiel | Imports/exports/rapports/settings/jobs op?rationnels MVP; g?n?ration synchrone, partage rapport explicite minimal. |

## 5. S?curit? (constats)

- RBAC `@PreAuthorize` pr?sent sur endpoints M10/M11 et autres modules (voir inventaire).
- M10: contr?le organisation + projet/p?rim?tre + confidentialit? + propri?taire/gestionnaire; tokens download/preview courts en DB; pas d?URL publique.
- M11: correction appliqu?e ? lecture import/rapport/export limit?e propri?taire/organisation/autorisations/partage explicite; rapports/imports hors org non expos?s (404).
- M11 partage: ressource explicite par rapport, r?vocation, expiration, audit; **pas d?acc?s global BAIL/projets**.
- M11 param?tres: garde-fou contre stockage de secrets (`secret/password/token/api_key/private_key/smtp/credential`).
- Antivirus M10: hook NoOp configurable (`SKIPPED` par d?faut) ? **non adapt? production sensible** sans scanner r?el.

## 6. Fonctionnalit?s M11 (?tat apr?s correction)

| Exigence | ?tat | D?tail |
|---|---|---|
| Jobs async (type/auteur/statut/progression/dates/erreur/r?sultat/r?f fichier/annulation) | Partiel | Champs pr?sents + annulation API; ex?cution synchrone (pas de worker/queue). |
| Imports CSV/Excel r?els | Partiel/OK | CSV/XLSX/XLS pars?s; g?o/projets/b?n?ficiaires/indicateurs persist?s r?ellement; erreurs par ligne; idempotence SHA-256+type+demandeur; contr?les colonnes/types/r?f?rences de base. |
| Exports CSV/XLSX/PDF | Partiel | Rapports g?n?r?s en JSON/CSV/XLSX/PDF avec donn?es r?elles; PDF/XLSX simples (sans templates avanc?s). |
| Rapports r?els (projet/indicateurs/r?alisations/b?n?ficiaires/risques/activit?s/?valuations) | OK (MVP) | Donn?es issues des tables m?tier; filtres p?rim?tre projet/org; contenu non limit? aux seules m?tadonn?es. |
| Partage explicite rapports | Partiel | Partage cible user/r?le, permission, expiration, r?vocation, historique; r?solution r?le cible non branch?e au lookup r?les utilisateur. |
| Param?tres/pr?f?rences/matrice risque | OK | Settings JSON, risk-matrix persist?e, pr?f?rences notification persist?es; garde-fou secrets. |
| Notifications | Partiel | Pr?f?rences/interfaces; pas de livraison r?elle (non valid?e). |
| Permissions/p?rim?tres rapports/imports/exports/jobs | OK (corrig?) | Anti-fuite org/propri?taire/partage; contr?les contr?leur + service. |

## 7. Non termin? / risques r?siduels

- Ex?cution asynchrone r?elle (queue/worker) pour imports/rapports lourds.
- Templates rapports PDF/Word avanc?s et versionnement m?tier complet de publication.
- R?solution de partage par r?le cible + r?gles bailleur/partenaire valid?es formellement.
- Imports m?tier avanc?s: r?gles d?upsert/identit? m?tier compl?tes par domaine, validations r?f?rentielles exhaustives, imports additionnels valid?s.
- Antivirus r?el M10 (ClamAV/ICAP) ; stockage S3/MinIO en production.
- OpenAPI statique: r?g?n?r?, mais la matrice ?endpoint -> test d?di? -> DTO? doit ?tre compl?t?e/automatis?e (certains endpoints couverts indirectement).
- Tests E2E bout-en-bout multi-modules (sc?nario complet 1->23) non automatis?s en un seul test d?int?gration d?di?; couverture actuelle par suites modulaires + verify global.
- Inventaire DB colonnes/FK/index exhaustif g?n?r? depuis sch?ma live non inclus dans ce rapport (? produire via introspection PostgreSQL en environnement de certification).

## 8. D?cisions m?tier encore n?cessaires

- R?gles de partage bailleurs/partenaires (qui peut partager, ? qui, visibilit? inter-organisation).
- Politique de publication/versionnement des rapports (brouillon/revue/publication/figement).
- Canaux notification r?els (email/in-app/push), fournisseurs, gabarits, r?gles PII.
- R?gles d?import par domaine (cl?s d?idempotence, upsert, conflits, r?f?rences obligatoires).
- Politique antivirus/r?tention/quota/stockage objet en production.

## 9. Crit?re de certification (conclusion)

**Certification conditionnelle (MVP technique)** : le backend compile, les migrations Flyway s?appliquent (V68), `mvnw clean verify` passe (365 tests, 0 ?chec), et l?OpenAPI est r?g?n?r?e depuis les contr?leurs.

**Non certifi? ?production compl?te / pr?t frontend sans r?serve?** : des ?carts restent (jobs asynchrones r?els, templates rapports avanc?s, r?gles de partage/import m?tier finalis?es, antivirus/stockage prod, E2E bout-en-bout 1->23 d?di?, inventaire DB live exhaustif).

## 10. Artefacts produits

- Rapport: `docs/certification/AUDIT_FINAL_CERTIFICATION.md`
- Matrice endpoints (scan contr?leurs): `docs/certification/ENDPOINT_MATRIX.csv`
- OpenAPI r?g?n?r?e: `docs/openapi/openapi.json` (337 paths, 492 schemas)
- Migration additive M11: `src/main/resources/db/migration/V68__finalize_m11_transversal_jobs_sharing.sql`

## 11. Limites de cet audit

- Inventaire DB "live" complet (tables/colonnes/types/PK/FK/index/contraintes) non extrait par introspection SQL dans ce rapport; la source de v?rit? reste les migrations V1..V68 + entit?s JPA + tests Flyway.
- La matrice endpoint indique la permission d?clar?e au contr?leur; elle ne remplace pas des tests RBAC par endpoint.
- Les tests E2E m?tier complets 1->23 sont couverts par briques modulaires existantes, pas par un unique sc?nario automatis? de bout en bout.
- M11: corrections r?elles appliqu?es (imports persistance, rapports r?els, anti-fuite, partage explicite, annulation, garde-fou secrets) mais finalisation "production" incompl?te (worker async, templates avanc?s, r?gles m?tier/import/partage formellement valid?es).
