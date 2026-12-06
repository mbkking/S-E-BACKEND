<!-- Document ADR-0018-modele-m4-formulaires-collecte.md : decisions de modele pour le module M4. -->
# ADR-0018 — Modèle M4 formulaires, collecte et synchronisation

**Statut :** Accepté (finalisation M4-FINAL, 2026-12-06)
**Date :** 2026-12-02 (décisions initiales) ; 2026-12-06 (finalisation)
**Sources :** Catalogue API §5 p.17-20 ; CDC BF-M4-01..08, SC-M4-01.

## Contexte

M4 couvre formulaires dynamiques, soumissions, workflow de validation, synchronisation offline idempotente et pièces jointes. Le périmètre inclut des préoccupations client (PWA/IndexedDB) et infra (chunk upload, antivirus, stockage objet) qui dépassent un MVP backend simple.

## Décisions initiales (validées)

1. **Modèle formulaire** : `forms`, `form_versions`, `form_questions` avec schéma JSONB pour options/règles conditionnelles.
2. **Versioning** : publication crée une version immuable ; les soumissions référencent `form_version`. Chaque version publiée reste identifiable par son `id` et son `versionNumber` (`GET /forms/{formId}/versions`, `publishedVersionId`).
3. **Soumissions** : `submissions`, `submission_versions`, `submission_decisions`, `sync_receipts`. `client_uuid` unique par soumission logique.
4. **Workflow** : BROUILLON, SOUMISE, VALIDEE_SUPERVISEUR, VALIDEE, REJETEE, A_CORRIGER. Validation finale par acteur différent du créateur ; rejet et demande de correction motivés ; une soumission rejetée peut être corrigée et resoumise (rejet non terminal).
5. **Sync** : `POST /sync/batch` idempotent ; réponse par item ACCEPTED/DUPLICATE/CONFLICT/REJECTED.
6. **Attachments** : stockage objet réel (M10) avec fragments, hash SHA-256 serveur, contrôle de type/taille et téléchargement sécurisé.
7. **Imports** : traitement réel CSV/Excel avec rapport d'erreurs par ligne et idempotence.

## Décisions de finalisation M4-FINAL (2026-12-06)

1. **Migration additive V56** : aucune modification de V22/V23/V36/V50 déjà appliquées. V56 ajoute les métadonnées de collecte, le stockage des pièces jointes, la propriété des appareils, l'historique d'import et la permission `attachment:read`.
2. **Collecte terrain** : `submissions.assigned_to`, `zone_id`, `collection_date`, `respondent_type`, `respondent_ref`, `beneficiary_id`. L'agent affecté, la zone et le bénéficiaire sont validés contre le projet et l'organisation du formulaire ; les coordonnées GPS sont bornées.
3. **Validation serveur (BF-M4-06)** : `SubmissionValidator` rejoue les contrôles à la création, à la soumission et à la synchronisation. Il vérifie les types (texte, nombre, date, booléen, choix, choix multiple, GPS, photo/fichier), les champs obligatoires, les options autorisées et les conditions `showIf`/`visibleIf`. Les brouillons sont validés sans exiger les champs obligatoires.
4. **Synchronisation offline** :
   - `sync_devices` matérialise le propriétaire d'un appareil ; un appareil déjà revendiqué par un autre utilisateur est refusé globalement (aucun receipt écrit).
   - `sync_receipts.owner_id` trace le propriétaire du receipt ; `GET /sync/status` exige que l'appareil appartienne à l'utilisateur authentifié **et** filtre les receipts par périmètre projet.
   - Les rejets (`REJECTED`/`CONFLICT`) ne sont pas persistés : le client peut corriger puis rejouer le même `clientUuid` (reprise après interruption).
   - `DUPLICATE` est renvoyé pour un `clientUuid` déjà synchronisé dans le même projet ; un doublon hors périmètre renvoie `CONFLICT` sans `serverId` (anti-fuite).
5. **Pièces jointes** : réutilisation de `ObjectStorageService`/`LocalObjectStorageService` (M10). Upload multipart direct (`POST /attachments/upload`) ou par fragments (`PUT /attachments/{id}/chunks/{n}`), taille maximale 20 Mo et fragment 1 Mo configurables. Validation extension/type MIME, hash SHA-256 calculé côté serveur, vérification du hash et de la taille déclarés, assemblage ordonné, finalisation, nettoyage périodique des uploads abandonnés (TTL 24 h), téléchargement soumis au propriétaire ou au périmètre projet.
6. **Import CSV/Excel** : Apache POI (XLSX/XLS) et commons-csv (CSV). Colonnes obligatoires `clientUuid` et `payloadJson`/`payload`/`answers` (alias tolérés), validation métier par ligne, rapport d'erreurs indexé par ligne, doublons intra-fichier et `clientUuid` déjà connus. Idempotence par SHA-256 du fichier + formulaire + créateur. Table dédiée `collection_import_jobs` (la table `import_jobs` de M11 reste réservée aux imports transversaux).
7. **Traitement partiel documenté** : chaque ligne valide est créée et soumise dans une transaction `REQUIRES_NEW` ; une ligne en erreur n'annule pas les lignes déjà importées. Le job expose `totalRows`, `importedRows`, `duplicateRows`, `errorRows` et `errors[]`.
8. **RBAC** : `attachment:read` est accordé aux rôles opérationnels (DIR, COORD, CP, SE, SUP, AGENT, FIN), jamais à ADMIN qui reste strictement technique (V52). `attachment:upload` reste porté par AGENT (V23).
9. **Contrats HTTP** : l'import M4 expose `POST /api/v1/imports/collections` et `GET /api/v1/imports/collections/{jobId}` pour ne pas entrer en collision avec `GET /api/v1/imports/{jobId}` de M11.

## Conséquences

- M4 est utilisable pour la collecte terrain, y compris avec une connectivité limitée : reprise par `clientUuid`, reçus de synchronisation, pièces jointes réelles et import différé.
- Le traitement d'import est partiel par conception ; les lignes valides sont conservées et les erreurs sont auditables par ligne.
- Le moteur conditionnel reste borné (`showIf`/`visibleIf` avec `equals`, `notEquals`, `in`) ; un moteur avancé reste hors périmètre.
- La PWA/IndexedDB, les notifications de workflow et l'antivirus ne sont pas couverts par le backend M4 (validation type/taille/hash uniquement pour les fichiers).
- Les migrations restent additives et les versions publiées ne sont jamais modifiées.
