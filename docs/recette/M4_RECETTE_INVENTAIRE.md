<!-- Document M4_RECETTE_INVENTAIRE.md : inventaire recette du Module 4 Formulaires, collecte, workflow et synchronisation offline. -->
# Recette — Module 4 (M4) Formulaires, collecte, workflow et synchronisation offline

## Métadonnées
- Module : M4 — Formulaires, collecte, workflow et synchronisation offline
- Branche : `m4-formulaires-collecte-sync`
- Statut : TESTÉ (audit M4-AUDIT 2026-12-05 : `mvnw verify` vert, 275 tests)
- Date : 2026-12-05 (livraison initiale 2026-12-02 ; audit 2026-12-05)
- Sources : Catalogue API §5 p.17-20 ; CDC BF-M4-01..08, CU-M4, SC-M4-01

## Livré
- V22/V23 : tables `forms`/`form_versions`/`submissions`/`submission_versions`/`submission_decisions`/`sync_receipts`/`attachments` + 16 permissions `form:*`/`submission:*`/`sync:*`/`attachment:upload`/`import:collections`.
- V50 (audit M4) : `sync_receipts.project_id` (+ FK, index, backfill depuis `submissions`) — permet de filtrer `GET /sync/status` par périmètre et de vérifier le périmètre d'un receipt sans soumission. Jamais de modification de V22/V23 appliquées.
- Formulaires : CRUD/liste, questions draft JSON, validate, publish version immuable, versions, offline-package, cycle de vie archive/expire/reactivate/status.
- Soumissions : create/list/detail, draft, submit, validate-supervisor, validate final, reject/request-correction (motif requis), corrections, history.
- Sync : `POST /sync/batch` idempotent par `clientUuid` (ACCEPTED/DUPLICATE/CONFLICT/REJECTED), `GET /sync/status` filtré par périmètre.
- Attachments MVP : upload-init/chunks/complete métadonnées simples, limitées au propriétaire (`createdBy`).
- Imports : stub explicite (400) MVP.

## Endpoints (32, tous protégés)

| Contrôleur | Endpoints | Droits (seed V23) |
|---|---|---|
| `FormController` | 15 (list, create, get, patch, questions ×3, validate, publish, versions, offline-package, archive, expire, reactivate, status) | `form:read/create/update/validate/publish` |
| `SubmissionController` | 11 (list, create, get, draft, submit, validate-supervisor, validate, reject, request-correction, corrections, history) | `submission:read/create/submit/validate_supervisor/validate/reject/correct` |
| `SyncController` | 2 (batch, status) | `sync:batch`, `sync:status` |
| `AttachmentController` | 3 (upload-init, chunks, complete) | `attachment:upload` |
| `ImportController` | 1 (stub 400) | `import:collections` |

## Vérification
- `.\\mvnw.cmd -B verify` : BUILD SUCCESS, **275 tests**, 0 échec, jar empaqueté (2026-12-05).
- `CollectionIntegrationTest` : **13/13 PASS** (2026-12-05, Docker/Testcontainers).
- `FlywayMigrationIntegrationTest` 3/3 (V50 appliquée) et `SeBackendApplicationTests` 3/3 (compteur V50).

## Couverture tests (audit M4-AUDIT)

| Test | Couverture |
|---|---|
| `formSubmissionAndSyncFlow` | Flux nominal : formulaire → question → validate → publish → soumission → submit → validate N1 → validate N2 (créateur≠validateur via tokenB) → history → sync ACCEPTED puis DUPLICATE. |
| `formLifecycleArchiveExpireReactivate` | status/expire/reactivate + publish. |
| `formListRequiresPermission` | 403 sur `GET /forms` sans permission. |
| `formLifecycleRequiresAuthentication` | 401 archive sans jeton. |
| `uncoveredM4EndpointsNominalCoverage` | **17 endpoints non testés** : liste forms 200, GET/PATCH formulaire, PATCH/DELETE question, versions, offline-package, liste/soumission détail 200, PATCH draft (v2), request-correction (400 sans motif puis A_CORRIGER), corrections, reject (400 sans motif puis REJETEE), `GET /sync/status` (ACCEPTED), upload-init/chunks/complete, stub imports (400). |
| `collectionEndpointsRejectUserWithoutPermission` | **403 isolés** (même organisation, aucun rôle) sur les **32 opérations** M4 + 401 sans jeton. |
| `collectionOnForeignOrganizationReturnsNotFound` | **404 périmètre** (admin d'une autre organisation) sur formulaires/soumissions (dont filtre `formId`), listes vides 200, sync REJECTED sans serverId ni receipt (anti-empoisonnement), `sync/status` vide, attachments étrangers 404. |
| `projectScopedAssignmentIsolatesCollectionPerimeter` | **Périmètre projet** (rôle SE affecté à un projet) : listes forms/soumissions filtrées sur le projet d'affectation, 404 sur accès directs (détail, `projectId`, `formId`, création), accès au projet d'affectation préservé. |
| `submissionCreateHidesForeignClientUuid` | **Oracle clientUuid** : doublon d'un autre projet → 404 masqué (jamais 409) ; doublon du même projet → 409 explicite. |
| `finalValidatorMustDifferFromCreator` | **Séparation des tâches** : validation finale par le créateur → 403 `ACCESS_DENIED`, par un autre validateur → 200 VALIDEE. |
| `syncStatusIsScopedToPerimeter` | **IDOR sync/status** : admin organisationnel voit ses devices, agent affecté à un projet ne voit que les receipts de son périmètre, admin étranger → liste vide (identique à un device inconnu). |
| `syncBatchNeverLeaksForeignServerId` | **IDOR sync/batch** : rejeu d'un `clientUuid` étranger → CONFLICT sans `serverId` (contenu de la réponse vérifié contre l'ID étranger) ; revendication d'un projet étranger → REJECTED sans `serverId`. |
| `attachmentChunkAndCompleteRequireOwnership` | **IDOR attachments** : un autre utilisateur (même organisation, ADMIN) → 404 sur chunks/complete ; propriétaire → 200. |

## Anomalies corrigées (audit M4-AUDIT, 2026-12-05)

| ID | Anomalie | Décision |
|---|---|---|
| M4-A1 | **Fuite multi-tenant des listes** : `FormService.list` et `SubmissionService.list` utilisaient `cb.conjunction()` sans aucun filtre — `GET /forms` et `GET /submissions` sans `projectId` retournaient les formulaires/soumissions de **toutes les organisations** ; le filtre `formId` acceptait un formulaire étranger (listes exposées, 404 absents contrairement aux accès directs `ScopeGuard`). | **Corrigé** — filtrage par projets accessibles (affectation organisation vs projet, aligné `DashboardService`/`ExecutionService`/M3-A1) + 404 masqué si `formId` hors périmètre. |
| M4-A2 | **Oracle de création (IDOR)** : `SubmissionService.create` vérifiait `findByClientUuid` **avant** `requireProject` — un clientUuid existant dans une autre organisation rendait 409 révélant son existence. | **Corrigé** — périmètre d'abord ; doublon hors projet → 404 masqué, doublon du même projet → 409 explicite. |
| M4-A3 | **Fuite `serverId` sync** : `SyncService.processItem` traitait les branches DUPLICATE **avant** `requireProject` — un clientUuid étranger renvoyait `serverId`/`serverReceivedAt` de la soumission étrangère ; les receipts d'un projet hors périmètre étaient écrits (empoisonnement possible du `client_uuid` par contrainte unique). | **Corrigé** — périmètre d'abord (hors périmètre : REJECTED générique **sans écriture de receipt**), doublon même projet → DUPLICATE + `serverId`, doublon autre projet → CONFLICT sans `serverId` ; receipts porteurs de `project_id` (V50). |
| M4-A4 | **IDOR `GET /sync/status`** : aucun contrôle de propriété sur `deviceId` (cadrage « Agent propriétaire ») — n'importe quel utilisateur listait les receipts de n'importe quel device. | **Corrigé** — filtrage des receipts par périmètre projet (V50 `project_id`, repli `submission.project`, couverture `ScopeGuard` parts incluses) ; device hors périmètre → **liste vide** (réponse identique à un device inconnu, anti-oracle). |
| M4-A5 | **IDOR attachments** : `PUT /attachments/{id}/chunks/{n}` et `POST /attachments/{id}/complete` n'avaient aucun contrôle de propriétaire alors que `upload-init` pose `createdBy`. | **Corrigé** — `createdBy == principal` exigé, sinon 404 masqué (`requireOwnedAttachment`). |
| M4-A6 | **Couverture incomplète** : 17 endpoints sur 32 sans aucun test ; aucun 401 (sauf archive), aucun 403 isolé, aucun 404 périmètre/projet, règle créateur≠validateur non testée, `sync/status` non testé. | **Corrigé** — `CollectionIntegrationTest` 4 → **13 tests** (cf. matrice ci-dessus). |
| M4-A7 | **Documentation** : `form:manage`, `submission:validate_n1`, `submission:validate_n2` référencés dans le tableau indicatif M0 §3.3 alors qu'aucune seed ne les utilise (réel : 16 permissions en V23). | **Corrigé** — note d'alignement étendue sous le tableau (réel `submission:validate_supervisor` = N1, `submission:validate` = N2). |
| M4-A8 | **Migration** : filtrage `sync/status` nécessite `sync_receipts.project_id`. | **Corrigé** — nouvelle migration **V50** (jamais de modification de V22) + `FlywayMigrationIntegrationTest` et `SeBackendApplicationTests` portés de V49 à V50. |

## Résidus / arbitrages à confirmer
- M4-V01 : schéma questions/règles en JSONB MVP ; moteur conditionnel avancé non implémenté.
- M4-V02 : workflow machine d'état stricte implémenté ; notifications non implémentées.
- M4-V03 : attachments chunked/réel, reprise, antivirus, stockage objet non implémentés (MVP métadonnées ; le stockage des fragments n'est pas persisté).
- M4-V04 : sync batch idempotent OK ; purge client/media offline non couverte backend.
- M4-V05 : import Excel/CSV collections non implémenté (stub 400 explicite, endpoint M11).
- M4-V06 : PWA/IndexedDB hors backend.
- **BF-M4-06** : validation serveur du payload (types/règles des questions) non implémentée — la réponse JSON est stockée sans contrôle de structure côté serveur.
- Validation : `@Valid` absent sur reject/request-correction/corrections (motif/payload validés en service → codes 400/409 corrects mais hors `@Valid`) ; `SyncBatchRequest.items` sans `@Size` (lots non bornés) ; `latitude`/`longitude` sans bornes (valeur hors plage `numeric(10,7)` → risque d'erreur serveur).
- Workflow : `REJETEE` est terminal (pas de réouverture) ; contrôle créateur≠validateur appliqué au **N2 uniquement** (N1 superviseur sans contrôle — à confirmer) ; `reactivate` ne nettoie pas `expiresAt` (un formulaire réactivé avec un `expiresAt` passé reste refusé à la synchronisation).
- Sync : un receipt `REJECTED`/`CONFLICT` verrouille définitivement le `clientUuid` (contrainte unique, rejeu → DUPLICATE sans `serverId`) ; les receipts historiques sans `project_id` (antérieurs à V50, sans soumission) sont exclus de `GET /sync/status` (périmètre non déterminable) ; les items hors périmètre ne laissent aucune trace dans `/sync/status` (choix anti-empoisonnement, le client ne revoit que la réponse du lot) ; résidu d'oracle : l'existence d'un `clientUuid` déjà connu reste confirmable (409 même projet / 404 étranger / CONFLICT sync) — `clientUuid` généré côté client en UUIDv4, non devinable.
- Périmètre : les listes M4 ne reflètent que les **affectations** — les partages de projet (M0) donnent l'accès au détail (`ScopeGuard`) mais pas la visibilité en liste (même observation que M3).
- `assignedToMe` sur `GET /forms` non implémenté MVP ; ADR-0018 toujours « Proposé ».
- OpenAPI N-09 détaillé M4 ; contrat inchangé en audit (aucun endpoint/schéma modifié) — régénération non requise.
