<!-- Recette et inventaire M10 gestion documentaire. -->
# Recette M10 — Gestion documentaire

## Périmètre livré
- Migrations V34/V35 : tables `documents`, `document_versions`, `document_download_tokens`, permissions `document:*`, affectations rôles.
- Domaine/application : `DocumentService`, stockage abstrait `ObjectStorageService` + impl locale `LocalObjectStorageService`, contrôles extension/taille/SHA-256, tokens download courts, confidentialité/scope/audit.
- API : `GET/POST /documents`, `POST /documents/upload-init`, `PUT /documents/{id}/content`, `POST /documents/{id}/finalize`, `GET /documents/{id}`, preview/download-url, versions, metadata, archive/restore, search, integrity, delete logique, `GET /documents/download?token=`.
- Sécurité : RBAC par permissions, `ScopeGuard` projet, contrôle `document:read_sensitive`, endpoint download par token autorisé en permitAll contrôlé applicativement.

## Vérification exécutée
- `mvnw -DskipTests compile` : BUILD SUCCESS.
- `mvnw -Dtest=DocumentIntegrationTest test` : 1/1 PASS (Docker/Testcontainers).

## Résidus / hors MVP
- Stockage S3/MinIO, URL présignées cloud natives, CDN.
- Antivirus réel ClamAV/scan pipeline garanti ; hook MVP `SKIPPED`.
- OCR/full-text indexing avancé, prévisualisation Office.
- DLP/rétention réglementaire avancée, contrôle MIME réel profond (Tika), quotas.
- OpenAPI N-09 détaillé complet, tests négatifs RBAC/scope/confidentialité, Postman dédié.
