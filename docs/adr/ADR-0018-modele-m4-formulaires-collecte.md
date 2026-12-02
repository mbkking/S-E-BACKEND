<!-- Document ADR-0018-modele-m4-formulaires-collecte.md : decisions de modele pour le module M4. -->
# ADR-0018 — Modèle M4 formulaires, collecte et synchronisation

**Statut :** Proposé (à valider avant M4-E1)  
**Date :** 2026-12-02  
**Sources :** Catalogue API §5 p.17-20 ; CDC BF-M4-01..08, SC-M4-01.

## Contexte

M4 couvre formulaires dynamiques, soumissions, workflow de validation, synchronisation offline idempotente et pièces jointes. Le périmètre inclut des préoccupations client (PWA/IndexedDB) et infra (chunk upload, antivirus, stockage objet) qui dépassent un MVP backend simple.

## Décisions proposées

1. **Modèle formulaire** : `forms`, `form_versions`, `form_questions` avec schéma JSONB pour options/règles conditionnelles.
2. **Versioning** : publication crée une version immuable ; les soumissions référencent `form_version`.
3. **Soumissions** : `submissions`, `submission_versions`, `submission_decisions`, `sync_receipts`. `client_uuid` unique par soumission logique.
4. **Workflow** : BROUILLON, SOUMISE, VALIDEE_SUPERVISEUR, VALIDEE, REJETEE, A_CORRIGER. Validation finale par acteur différent du créateur.
5. **Sync** : `POST /sync/batch` idempotent ; réponse par item ACCEPTED/DUPLICATE/CONFLICT/REJECTED.
6. **Attachments MVP** : métadonnées + endpoint upload simple ; chunked/reprise/antivirus marqué À VALIDER/HORS LOT MVP.
7. **Imports** : endpoint accepté, traitement simplifié/stub explicite selon capacité du lot.

## Conséquences

- Permet livraison incrémentale testable sans bloquer sur PWA/infra fichier avancée.
- Nécessite ADR/recette explicites pour les écarts MVP vs Catalogue complet.
