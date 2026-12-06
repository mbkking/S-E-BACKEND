<!-- Recette et inventaire M10 gestion documentaire. -->
# Recette M10 - Gestion documentaire

## Perimetre livre
- Migrations additives V66/V67 (V34/V35 conservees) : `documents.organization_id/antivirus_status/storage_provider`, index, permission `document:preview` + mappings roles operationnels (ADMIN exclu).
- Domaine/application : `DocumentService` durci, stockage abstrait `ObjectStorageService` + `LocalObjectStorageService` prive, controles extension/MIME/taille/nom securise/SHA-256 serveur, reprise upload (append+offset), finalisation atomique, tokens courts download/preview, confidentialite/scope/organisation/proprietaire, audit.
- API : CRUD/consultation/recherche, upload-init/content/finalize, versions, historique, comparaison versions, preview/download-url, archive/restore, integrity, delete logique, download par token.
- Securite : RBAC par permissions, `ScopeGuard` projet, controle organisation (anti-fuite inter-tenant), `document:read_sensitive`, endpoint download par token controle applicativement.

## Verification executee
- `mvnw clean test-compile` : OK (JAVA_HOME JDK 21).
- `mvnw -Dtest=DocumentIntegrationTest` : **8/8 PASS** (Docker/Testcontainers).
- `mvnw clean verify` : **BUILD SUCCESS, 363 tests, 0 echec, 0 erreur** (Docker/Testcontainers, PostgreSQL 18.4).

## Cas couverts par tests
- Cycle de vie complet : creation, upload-init, upload, finalisation, lecture, recherche, versions, download URL + telechargement token, metadata, archivage/restauration, integrite, suppression logique.
- Versionnage : ajout version v2, finalisation, historique, comparaison metadonnees (nom/hash changes).
- Rejets : extension interdite, MIME incoherent, taille hors limites.
- Corruption/integrite : finalisation sans contenu, SHA-256 fourni incorrect (conflit).
- Token : token inconnu rejete.
- RBAC/scope/confidentialite : sans permission => 403 ; document d'une autre organisation/projet hors perimetre => 404 (anti-fuite) ; document confidentiel hors organisation => 404.

## Residus / hors MVP
- Stockage S3/MinIO reel, URL presignees cloud natives, CDN.
- Antivirus reel (ClamAV/ICAP) ; mode par defaut `SKIPPED` NoOp explicitement non adapte a une production exigeant scan reel.
- OCR/full-text indexing avance, previsualisation Office.
- DLP/retention reglementaire avancee, scan MIME profond (Tika), quotas.
- Test d'integration avec scanner antivirus reel (necessite infrastructure externe).
