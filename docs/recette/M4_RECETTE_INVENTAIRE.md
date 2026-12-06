<!-- Document M4_RECETTE_INVENTAIRE.md : inventaire recette du Module 4 Formulaires, collecte, workflow et synchronisation offline. -->
# Recette — Module 4 (M4) Formulaires, collecte, workflow et synchronisation offline

## Métadonnées
- Module : M4 — Formulaires, collecte, workflow et synchronisation offline
- Branche : `m4-formulaires-collecte-sync`
- Statut : TESTÉ (M4-FINAL 2026-12-06 : `mvnw verify` vert, **334 tests**)
- Date : 2026-12-02 (livraison initiale) ; 2026-12-05 (audit M4-AUDIT) ; 2026-12-06 (finalisation M4-FINAL)
- Sources : Catalogue API §5 p.17-20 ; CDC BF-M4-01..08, CU-M4, SC-M4-01

## Livré
- V22/V23 : tables `forms`/`form_versions`/`submissions`/`submission_versions`/`submission_decisions`/`sync_receipts`/`attachments` + 16 permissions `form:*`/`submission:*`/`sync:*`/`attachment:upload`/`import:collections`.
- V50 (audit M4) : `sync_receipts.project_id` (+ FK, index, backfill) — filtrage de `GET /sync/status` par périmètre et vérification du périmètre d'un receipt sans soumission.
- V56 (M4-FINAL, additive) :
  - collecte : `submissions.assigned_to`, `zone_id`, `collection_date`, `respondent_type`, `respondent_ref`, `beneficiary_id` (+ FK/index/check) ;
  - pièces jointes : `storage_key`, `chunk_count`, `finalized_at`, `expires_at` + statut `UPLOADING` ;
  - synchronisation : table `sync_devices` (propriétaire d'appareil) et `sync_receipts.owner_id` ;
  - import : table `collection_import_jobs` (dédiée M4, distincte de `import_jobs` de M11) ;
  - permission `attachment:read` accordée aux rôles opérationnels (jamais à ADMIN, qui reste technique).
- Formulaires : CRUD/liste, questions (types normalisés, options, obligatoires, conditions `showIf`/`visibleIf`, sections, ordre), validate, publish avec version immuable (`publishedVersionId`, `versionNumber`), versions, offline-package, archive/expire/reactivate/status.
- Collecte : create/list/detail, brouillon, soumission, validation superviseur, validation finale, rejet et demande de correction motivés, correction, historique. Métadonnées agent/projet/zone/date/répondant/bénéficiaire, justificatifs. Rejet non terminal (correction puis resoumission).
- Validation serveur BF-M4-06 : types, obligatoires, options, GPS, fichiers et conditions d'affichage rejoués à la création, à la soumission et à la synchronisation (`SubmissionValidator`).
- Synchronisation : `POST /sync/batch` idempotent par `clientUuid` (ACCEPTED/DUPLICATE/CONFLICT/REJECTED), appareil appartenant à un seul utilisateur (`sync_devices`), receipts `owner_id`, `GET /sync/status` réservé au propriétaire de l'appareil et filtré par périmètre. Les rejets ne sont pas persistés : le client peut corriger et rejouer le même `clientUuid`.
- Pièces jointes : transfert réel des octets via `ObjectStorageService`/`LocalObjectStorageService` (M10), upload multipart direct ou par fragments (1 Mo, max 20 Mo), validation extension/type MIME, hash SHA-256 serveur, vérification hash/taille, assemblage ordonné, finalisation, téléchargement sécurisé, suppression propriétaire, nettoyage planifié des uploads abandonnés (TTL 24 h).
- Imports : traitement réel CSV/XLSX/XLS (Apache POI + commons-csv), colonnes `clientUuid` et `payloadJson`/`payload`/`answers` (alias), validation métier, erreurs par ligne, doublons intra-fichier et `clientUuid` connus, idempotence par SHA-256 + formulaire + créateur, job `collection_import_jobs`, traitement partiel par ligne (`REQUIRES_NEW`).

## Endpoints (38, tous protégés)

| Contrôleur | Endpoints | Droits (seed V23/V56) |
|---|---|---|
| `FormController` | 15 (list, create, get, patch, questions ×3, validate, publish, versions, offline-package, archive, expire, reactivate, status) | `form:read/create/update/validate/publish` |
| `SubmissionController` | 12 (list avec `assignedToMe`, create, get, attachments, draft, submit, validate-supervisor, validate, reject, request-correction, corrections, history) | `submission:read/create/submit/validate_supervisor/validate/reject/correct` |
| `SyncController` | 2 (batch, status) | `sync:batch`, `sync:status` |
| `AttachmentController` | 7 (upload-init, upload multipart, chunks, complete, get, download, delete) | `attachment:upload`, `attachment:read` |
| `ImportController` | 2 (`POST /imports/collections`, `GET /imports/collections/{jobId}`) | `import:collections` |

> `GET /api/v1/imports/{jobId}` reste réservé à M11 (`TransversalImportController`) ; M4 utilise `/imports/collections/{jobId}`.

## Vérification
- `.\mvnw.cmd -B verify` : BUILD SUCCESS, **334 tests**, 0 échec, 0 erreur, jar empaqueté (2026-12-06).
- `CollectionIntegrationTest` : **19/19 PASS** (Docker/Testcontainers).
- `FlywayMigrationIntegrationTest` 3/3 (V56 appliquée) et `SeBackendApplicationTests` 3/3 (compteur V56).

## Couverture tests (M4-FINAL)

| Test | Couverture |
|---|---|
| `formSubmissionAndSyncFlow` | Flux nominal : formulaire → question → validate → publish → soumission → submit → validate N1 → validate N2 (créateur≠validateur via tokenB) → history → sync ACCEPTED puis DUPLICATE. |
| `formLifecycleArchiveExpireReactivate` | status/expire/reactivate + publish. |
| `formListRequiresPermission` | 403 sur `GET /forms` sans permission. |
| `formLifecycleRequiresAuthentication` | 401 archive sans jeton. |
| `uncoveredM4EndpointsNominalCoverage` | Couverture nominale des endpoints restants : liste forms, GET/PATCH formulaire, PATCH/DELETE question, versions, offline-package, listes/détail soumissions, brouillon, request-correction, corrections, reject, `GET /sync/status`, upload-init/chunks/complete, imports. |
| `collectionEndpointsRejectUserWithoutPermission` | 403 isolés (même organisation, aucun rôle) sur les opérations M4 + 401 sans jeton. |
| `collectionOnForeignOrganizationReturnsNotFound` | 404 périmètre (admin étranger) sur formulaires/soumissions, listes vides, sync REJECTED sans `serverId`, `sync/status` vide, attachments étrangers 404. |
| `projectScopedAssignmentIsolatesCollectionPerimeter` | Périmètre projet : listes filtrées, 404 sur accès directs, accès au projet d'affectation préservé. |
| `submissionCreateHidesForeignClientUuid` | Oracle `clientUuid` : doublon d'un autre projet → 404 masqué ; même projet → 409 explicite. |
| `finalValidatorMustDifferFromCreator` | Séparation des tâches : validation finale par le créateur → 403 ; par un autre validateur → 200 VALIDEE. |
| `syncStatusIsScopedToDeviceOwnerAndPerimeter` | IDOR `sync/status` : appareil d'autrui → liste vide ; propriétaire filtré par périmètre projet. |
| `syncBatchNeverLeaksForeignServerId` | IDOR `sync/batch` : `clientUuid` étranger → CONFLICT sans `serverId` ; projet étranger → REJECTED sans `serverId`. |
| `attachmentChunkAndCompleteRequireOwnership` | IDOR attachments : autre utilisateur (même organisation) → 404 sur chunks/complete ; propriétaire → 200. |
| `attachmentRejectsInvalidTypeOversizeAndCorruption` | Mauvais type (`.exe`), taille déclarée > 20 Mo → 400 ; hash déclaré incohérent → 409 et contenu assemblé supprimé. |
| `attachmentMultipartUploadAndSecureDownload` | Upload multipart réel, octets téléchargés identiques, liste par soumission, autre organisation → 404. |
| `submissionRejectsIncompatibleFormVersion` | Version de formulaire incompatible → 400 ; version valide acceptée. |
| `syncDeviceBelongsToSingleUserAndRejectedItemsCanBeReplayed` | Appareil appartenant à un seul utilisateur ; rejet non terminal (même `clientUuid` rejoué après correction → ACCEPTED puis DUPLICATE). |
| `importCollectionsCsvAndExcelAreRealAndIdempotent` | Import CSV réel, job consultable, ré-import du même fichier → `duplicateFile=true`, XLSX réel généré par POI. |
| `importRejectsWrongFormatAndCorruptedFile` | Mauvais format → 400 ; XLSX corrompu → 400. |

## Anomalies corrigées (audit M4-AUDIT, 2026-12-05)

| ID | Anomalie | Décision |
|---|---|---|
| M4-A1 | **Fuite multi-tenant des listes** : `FormService.list` et `SubmissionService.list` partaient de `cb.conjunction()` sans filtre — `GET /forms`/`GET /submissions` sans `projectId` retournaient toutes les organisations ; `formId` étranger exposait des listes. | **Corrigé** — filtrage par projets accessibles + 404 masqué si `formId` hors périmètre. |
| M4-A2 | **Oracle de création (IDOR)** : `SubmissionService.create` vérifiait `findByClientUuid` avant `requireProject` (409 inter-tenant). | **Corrigé** — périmètre d'abord ; doublon hors projet → 404 masqué, même projet → 409. |
| M4-A3 | **Fuite `serverId` sync** : branches DUPLICATE traitées avant `requireProject`. | **Corrigé** — périmètre d'abord, rejet sans receipt, CONFLICT sans `serverId`, `project_id` sur les receipts (V50). |
| M4-A4 | **IDOR `GET /sync/status`** : aucun contrôle de propriété sur `deviceId`. | **Corrigé** — filtrage par périmètre (V50), device hors périmètre → liste vide. |
| M4-A5 | **IDOR attachments** : chunks/complete sans contrôle de propriétaire. | **Corrigé** — `createdBy == principal`, 404 masqué. |
| M4-A6 | **Couverture incomplète** : 17 endpoints sur 32 sans test. | **Corrigé** — `CollectionIntegrationTest` 4 → 13 puis 19 tests. |
| M4-A7 | **Documentation RBAC** : permissions `form:manage`, `submission:validate_n1/n2` fantômes. | **Corrigé** — note d'alignement (réel : `submission:validate_supervisor` = N1, `submission:validate` = N2). |
| M4-A8 | **Migration** : filtrage `sync/status` nécessite `sync_receipts.project_id`. | **Corrigé** — V50 additive. |

## Anomalies corrigées (M4-FINAL, 2026-12-06)

| ID | Anomalie | Décision |
|---|---|---|
| M4-F1 | **Pièces jointes non réelles** : l'initialisation et les fragments ne stockaient pas d'octets ; pas de hash serveur, pas de téléchargement, pas de nettoyage. | **Corrigé** — `AttachmentService` réel via M10 : multipart/fragments stockés, assemblage ordonné, SHA-256 serveur, type/taille, finalisation, download sécurisé, suppression, nettoyage `@Scheduled`. |
| M4-F2 | **Import simulé** : `POST /imports/collections` renvoyait 400 « non implémenté ». | **Corrigé** — lecture CSV/XLSX/XLS (POI/commons-csv), colonnes et validation métier, erreurs par ligne, doublons, idempotence, job `collection_import_jobs`. |
| M4-F3 | **Propriété des appareils non vérifiée** : un utilisateur pouvait consulter les reçus d'un appareil d'autrui. | **Corrigé** — `sync_devices` (appareil → propriétaire unique), refus global d'un appareil d'autrui, `sync_receipts.owner_id`, `GET /sync/status` réservé au propriétaire + périmètre. |
| M4-F4 | **BF-M4-06 non implémenté** : le payload était stocké sans contrôle de structure. | **Corrigé** — `SubmissionValidator` (types, obligatoires, options, GPS, fichiers, conditions), rejoué à la création/soumission/sync. |
| M4-F5 | **Métadonnées de collecte absentes** : pas d'agent affecté, zone, date, répondant/bénéficiaire. | **Corrigé** — V56 + `SubmissionService.applyCollectionMetadata` (cohérence projet/organisation, bornes GPS, répondant requis). |
| M4-F6 | **Conflits M11** : table `import_jobs` et mapping `GET /imports/{jobId}` déjà utilisés. | **Corrigé** — table `collection_import_jobs` et endpoint `/imports/collections/{jobId}`. |
| M4-F7 | **Import 500** : `AuditService.record` en propagation MANDATORY sans transaction. | **Corrigé** — `@Transactional` sur `importCollections`, lignes en `REQUIRES_NEW` (partiel documenté), job FAILED persisté dans une transaction séparée. |
| M4-F8 | **RBAC** : V56 aurait re-accordé `attachment:upload/read` à ADMIN, contraire à V52 (ADMIN strictement technique). | **Corrigé** — `attachment:read` uniquement aux rôles opérationnels ; invariant RBAC vérifié. |
| M4-F9 | **Tests d'identité fragiles** : comptages globaux d'audit/sessions dans une base Testcontainer partagée. | **Corrigé** — filtrage par acteur dans `AuditIntegrationTest`/`AuthLoginIntegrationTest` ; pas de baisse de couverture. |

## Résidus / arbitrages à confirmer
- M4-V01 : moteur conditionnel borné (`showIf`/`visibleIf` : `equals`, `notEquals`, `in`) ; un moteur avancé reste hors périmètre.
- M4-V02 : notifications de workflow non implémentées (hors backend M4).
- M4-V03 : antivirus non intégré ; la validation couvre extension/type MIME, taille et hash SHA-256. PWA/IndexedDB hors backend.
- M4-V05 : import partiel par conception — les lignes valides sont conservées, les erreurs sont rapportées par ligne ; pas d'atomicité globale du fichier.
- Workflow : `REJETEE` n'est plus terminal (correction possible) ; le contrôle créateur≠validateur s'applique à la validation finale N2 (règle du cadrage) ; la validation superviseur N1 n'impose pas cette séparation.
- Sync : un receipt `REJECTED`/`CONFLICT` n'est pas persisté (reprise) ; les receipts `ACCEPTED`/`DUPLICATE` restent la source de `GET /sync/status`. Un appareil est définitivement rattaché au premier utilisateur qui le revendique.
- Périmètre : les listes M4 reflètent les affectations ; les partages de projet (M0) donnent l'accès au détail mais pas la visibilité en liste (même observation que M3).
- OpenAPI : export régénéré depuis `/v3/api-docs` (**286 paths, 423 schémas**), incluant `/attachments/upload`, `/attachments/{id}`, `/attachments/{id}/download`, `/submissions/{id}/attachments` et `/imports/collections/{jobId}`.
