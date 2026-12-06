<!-- ADR M10 gestion documentaire. -->
# ADR-0024 — Modèle M10 gestion documentaire

## Statut
Accepté (2026-12-04) — finalisé (2026-12-06) : M10-V01..V08 validés, service documentaire privé sécurisé.

## Contexte
Catalogue §11 exige stockage objet privé, versionnage immuable SHA-256, contrôles fichier/antivirus, URLs signées, confidentialité et audit téléchargements.

## Décisions
- **M10-V01** : abstraction stockage objet ; implémentation locale privée MVP (hors webroot), nom de fichier aléatoire côté stockage.
- **M10-V02** : flow upload-init/content/finalize ; reprise par chunks (append + offset) ; download/preview via token court contrôlé (pas d'URL publique).
- **M10-V03** : contrôles taille/extension/MIME cohérent, nom de fichier sécurisé (pas de chemin), SHA-256 calculé serveur, vérification d'intégrité.
- **M10-V04** : versions immuables en `document_versions` ; nouvelle version = nouvel enregistrement ; historique + comparaison de métadonnées.
- **M10-V05** : confidentialité + ScopeGuard + contrôle organisation/projet + `document:read_sensitive` ; audit create/upload/finalize/download/archive/restore/delete.
- **M10-V06** : recherche SQL simple ; prévisualisation limitée aux types sûrs.
- **M10-V07** : antivirus configurable (`app.document.antivirus`). Mode par défaut `SKIPPED` = **NoOp** (aucun scan réel) — explicitement non adapté à une production exigeant une analyse antivirus réelle ; branchement scanner externe requis en production.
- **M10-V08** : permissions complémentaires (`document:preview`) et mappings opérationnels (V67) ; ADMIN exclu des droits métier documentaires.

## Conséquences
- MVP livrable sans infra S3/AV complète.
- Nécessite durcissement infra/sécurité avant production sensible (antivirus réel, S3/MinIO, quotas, DLP/rétention avancée).
- Migration additive V66/V67 sans réécrire V34/V35.
