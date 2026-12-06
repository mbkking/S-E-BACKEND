<!-- Document de cadrage M10 Gestion documentaire. -->
# Cadrage M10 - Gestion documentaire

## Metadonnees
- Module : M10 - Gestion documentaire
- Source : Catalogue API ?11 p.34-36
- Branche : `main` (finalisation)
- Statut : finalise (V66+V67, 2026-12-06)
- Date : 2026-12-04 (cadrage) / 2026-12-06 (finalisation)

## Perimetre Catalogue (?11)
Centralise documents, photos, listes de presence, PV et justificatifs, avec classement, confidentialite, versionnage, previsualisation, telechargement et archivage.

## Regles metier / validations (SOURCE)
- Stockage objet prive distinct de PostgreSQL ; la base conserve metadonnees et cle de stockage.
- Chaque version est immuable et possede empreinte SHA-256 ; nouvelle version = nouvel enregistrement.
- Verifier extension, MIME, taille, antivirus et noms de fichiers securises ; ne jamais exposer directement un bucket public.
- Acces selon projet, categorie, confidentialite et droits de la donnee source ; URL/token de telechargement a duree courte.
- Archiver sans ecraser les anciennes versions ; audit des telechargements sensibles.
- Suppression logique si non requis/valide ; conservation reglementaire.

## Endpoints Catalogue
| Methode | Endpoint | Fonction | Droits |
|---|---|---|---|
| GET | `/documents` | projectId, category, confidentiality, q, page, size | `document:read` |
| POST | `/documents` | creer metadonnees et initialiser depot | `document:create` |
| POST | `/documents/upload-init` | obtenir session d'upload | `document:create` |
| PUT | `/documents/{id}/content` | televerser fichier (reprise append+offset) | `document:create` |
| POST | `/documents/{id}/finalize` | verifier taille, MIME, hash et antivirus | `document:create` |
| GET | `/documents/{documentId}` | metadonnees et version courante | `document:read` |
| GET | `/documents/{id}/preview` | previsualisation autorisee (types surs) | `document:preview` |
| GET | `/documents/{id}/download-url` | URL/token courte duree | `document:download` |
| POST | `/documents/{id}/versions` | ajouter nouvelle version sans ecraser | `document:update` |
| GET | `/documents/{id}/versions` | historique versions et hashes | `document:read` |
| GET | `/documents/{id}/versions/compare` | comparaison metadonnees de deux versions | `document:read` |
| GET | `/documents/{id}/history` | historique documentaire (versions) | `document:read` |
| GET | `/documents/{id}/versions/{versionId}/download-url` | telecharger version precise | `document:download` |
| PATCH | `/documents/{id}/metadata` | titre, categorie, confidentialite, liens | `document:update` |
| POST | `/documents/{id}/archive` | archiver avec motif | `document:archive` |
| POST | `/documents/{id}/restore` | restaurer visibilite si autorise | `document:archive` |
| GET | `/documents/search` | recherche et filtres | `document:read` |
| GET | `/documents/{id}/integrity` | hash SHA-256 et verification | `document:integrity` |
| DELETE | `/documents/{id}` | suppression logique | `document:delete` |
| GET | `/documents/download?token=` | telechargement par token court (controle applicatif) | token valide |

## Arbitrages valides / appliques
- **M10-V01 (stockage MVP)** : abstraction `ObjectStorageService` ; implementation locale privee (filesystem hors webroot) + metadonnees/cles en PostgreSQL. Interface compatible branchement S3/MinIO.
- **M10-V02 (upload MVP)** : flow `POST /documents` + `upload-init` + `PUT /content` (append+offset pour reprise) + `finalize` ; download/preview via token court en DB (pas de bucket public).
- **M10-V03 (securite fichiers)** : taille max configurable (20 Mo), whitelist extension, controle MIME coherent avec extension, nom de fichier securise (pas de chemin/traversal), nom stockage aleatoire, SHA-256 calcule serveur, verification integrite.
- **M10-V04 (versionnage/immutabilite)** : table `document_versions` immuable ; nouvelle version = nouvel enregistrement ; metadonnees document modifiables, contenu versionne non ecrase. Historique + comparaison metadonnees.
- **M10-V05 (confidentialite/acces)** : niveaux `PUBLIC_PROJECT, PROJECT, CONFIDENTIAL, RESTRICTED` ; controle ScopeGuard projet + organisation + `document:read_sensitive` pour confidentiel/restricted ; audit download/preview/upload/finalize/archive/delete.
- **M10-V06 (recherche/preview)** : recherche MVP SQL `ILIKE` sur titre ; previsualisation limitee aux types surs (PDF/image/text/csv) via endpoint controle.
- **M10-V07 (antivirus)** : hook configurable `app.document.antivirus`. Defaut `SKIPPED` = NoOp (aucun scan reel) ? explicitement non adapte a une production exigeant une analyse antivirus reelle. Brancher un scanner externe avant production sensible.
- **M10-V08 (RBAC)** : V67 ajoute `document:preview` et mappings operationnels ; ADMIN reste strictement technique (V52).

## Ecarts assumes / hors scope
- S3/MinIO reel, CDN, URL presignee cloud native (abstraction prete).
- Antivirus reel ClamAV/ICAP/pipeline garanti (hook seulement).
- OCR/full-text indexing, previsualisation Office.
- DLP/retention reglementaire avancee, quotas fins, scan MIME profond (Tika).
