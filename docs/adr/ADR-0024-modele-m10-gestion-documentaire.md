<!-- ADR M10 gestion documentaire. -->
# ADR-0024 — Modèle M10 gestion documentaire

## Statut
Proposé (2026-12-04) — en attente validation M10-V01..V06.

## Contexte
Catalogue §11 exige stockage objet privé, versionnage immuable SHA-256, contrôles fichier/antivirus, URLs signées, confidentialité et audit téléchargements.

## Décisions proposées
- **M10-V01** : abstraction stockage objet ; implémentation locale privée MVP.
- **M10-V02** : flow upload/init/content/finalize ; download via token court contrôlé MVP.
- **M10-V03** : contrôles taille/extension/MIME/SHA-256 ; antivirus par hook.
- **M10-V04** : versions immuables en `document_versions` ; archive/suppression logique.
- **M10-V05** : confidentialité + ScopeGuard + permissions sensibles + audit.
- **M10-V06** : recherche SQL simple ; preview contrôlée types sûrs.

## Conséquences
- MVP livrable sans infra S3/AV complète.
- Nécessite durcissement infra/sécurité avant production sensible.
