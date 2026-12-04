<!-- Document de cadrage M10 Gestion documentaire. -->
# Cadrage M10 — Gestion documentaire

## Métadonnées
- Module : M10 — Gestion documentaire
- Source : Catalogue API §11 p.34-36
- Branche : `m10-gestion-documentaire`
- Statut : E0-E3 MVP livré sur branche (arbitrages M10-V01..V06 validés)
- Date : 2026-12-04

## Périmètre Catalogue (§11)
Centralise documents, photos, listes de présence, PV et justificatifs, avec classement, confidentialité, versionnage, prévisualisation, téléchargement et archivage.

## Règles métier / validations (SOURCE)
- Stockage objet privé distinct de PostgreSQL ; la base conserve métadonnées et clé de stockage.
- Chaque version est immuable et possède empreinte SHA-256 ; nouvelle version = nouvel enregistrement.
- Vérifier extension, MIME réel, taille, antivirus et noms aléatoires ; ne jamais exposer directement un bucket public.
- Accès selon projet, catégorie, confidentialité et droits de la donnée source ; URL signée de courte durée.
- Archiver sans écraser les anciennes versions ; audit des téléchargements sensibles.
- Suppression logique si non requis/validé ; conservation réglementaire.

## Endpoints Catalogue
| Méthode | Endpoint | Fonction | Droits indicatifs |
|---|---|---|---|
| GET | `/documents` | projectId, category, confidentiality, q, page, size | Utilisateur autorisé |
| POST | `/documents` | créer métadonnées et initialiser dépôt | CHEF DE PROJET/SE/Agent selon droits |
| POST | `/documents/upload-init` | obtenir upload URL ou session multipart | Utilisateur autorisé |
| PUT | `/documents/{id}/content` | téléverser fichier ou compléter multipart | Propriétaire |
| POST | `/documents/{id}/finalize` | vérifier taille, MIME, hash et antivirus | Propriétaire/système |
| GET | `/documents/{documentId}` | métadonnées et versions | Périmètre + confidentialité |
| GET | `/documents/{id}/preview` | prévisualisation autorisée | Périmètre + confidentialité |
| GET | `/documents/{id}/download-url` | URL signée courte durée | Périmètre + confidentialité |
| POST | `/documents/{id}/versions` | ajouter nouvelle version sans écraser | CHEF DE PROJET/SE |
| GET | `/documents/{id}/versions` | historique versions et hashes | Périmètre projet |
| GET | `/documents/{id}/versions/{versionId}/download-url` | télécharger version précise | Périmètre + confidentialité |
| PATCH | `/documents/{id}/metadata` | titre, catégorie, confidentialité, liens | CHEF DE PROJET/SE |
| POST | `/documents/{id}/archive` | archiver avec motif | CHEF DE PROJET/ADMIN habilité |
| POST | `/documents/{id}/restore` | restaurer visibilité si autorisé | CHEF DE PROJET/ADMIN habilité |
| GET | `/documents/search` | recherche plein texte et filtres | Utilisateur autorisé |
| GET | `/documents/{id}/integrity` | hash SHA-256 et résultat vérification | CHEF DE PROJET/ADMIN |
| DELETE | `/documents/{id}` | suppression logique si non requis/validé ; conservation réglementaire | Droit spécifique |

## Contrats JSON de référence (SOURCE)
- Création métadonnées : `projectId, title, category, confidentiality, relatedEntityType, relatedEntityId, fileName, contentType, sizeBytes`.
- Finalisation : `storageUploadId, sha256`.

## Arbitrages validés (M10-V01..V06)
- **M10-V01 (stockage MVP)** : pas de bucket S3/MinIO en MVP local ; stockage objet abstrait avec implémentation locale privée (filesystem hors webroot) + métadonnées/clés en PostgreSQL. Interface `ObjectStorageService` pour branchement S3 ultérieur.
- **M10-V02 (upload MVP)** : flow simplifié `POST /documents` (métadonnées) + `PUT /documents/{id}/content` multipart/octet + `POST /documents/{id}/finalize` ; `upload-init` retourne session locale opaque. URL signée download simulée par endpoint contrôlé avec token court en DB (pas de bucket public).
- **M10-V03 (sécurité fichiers)** : contrôle taille max configurable, extension whitelist, détection MIME réelle (Tika/probe), nom stockage aléatoire, SHA-256 calculé serveur. Antivirus : hook interface, implémentation MVP `NoOp` ou `ClamAV` configurable (à valider).
- **M10-V04 (versionnage/immutabilité)** : table `document_versions` immuable ; nouvelle version = nouveau fichier + hash ; métadonnées document modifiables, contenu versionné non écrasé. Archivage/suppression logique par statut.
- **M10-V05 (confidentialité/accès)** : niveaux `PUBLIC_PROJECT, PROJECT, CONFIDENTIAL, RESTRICTED` (MVP) ; contrôle via ScopeGuard projet + permission `document:read_sensitive` pour confidentiel/restricted ; audit download/preview.
- **M10-V06 (recherche/preview)** : recherche MVP SQL `ILIKE` sur titre/nom/catégorie ; prévisualisation limitée aux types sûrs (PDF/image) via endpoint contrôlé. Full-text avancé différé.

## Hors scope MVP
- S3/MinIO réel, CDN, URL présignée cloud native.
- Antivirus ClamAV intégré garanti en CI/runtime (hook seulement).
- OCR/full-text indexing, prévisualisation Office.
- DLP/rétention réglementaire avancée.
