<!-- Document M4_RECETTE_INVENTAIRE.md : inventaire recette du Module 4 Formulaires, collecte, workflow et synchronisation offline. -->
# Recette — Module 4 (M4) Formulaires, collecte, workflow et synchronisation offline

## Métadonnées
- Module : M4 — Formulaires, collecte, workflow et synchronisation offline
- Branche : `m4-formulaires-collecte-sync`
- Statut : TESTÉ (tests ciblés PASS)
- Date : 2026-12-02
- Sources : Catalogue API §5 p.17-20 ; CDC BF-M4-01..08, CU-M4, SC-M4-01

## Livré
- V22/V23 : tables forms/form_versions/submissions/submission_versions/submission_decisions/sync_receipts/attachments + permissions.
- Formulaires : CRUD/liste, questions draft JSONB, validate, publish version immuable, versions, offline-package.
- Soumissions : create/list/detail, draft, submit, validate-supervisor, validate final, reject/request-correction (motif requis), corrections, history.
- Sync : `POST /sync/batch` idempotent par `clientUuid` (ACCEPTED/DUPLICATE/CONFLICT/REJECTED), `GET /sync/status`.
- Attachments MVP : upload-init/chunks/complete métadonnées simples.
- Imports : stub explicite (400) MVP.

## Vérification
- `.\mvnw.cmd -DskipTests compile` : BUILD SUCCESS.
- `.\mvnw.cmd "-Dtest=CollectionIntegrationTest" test` : 1/1 PASS (Docker/Testcontainers).

## Résidus / arbitrages à confirmer
- M4-V01 : schéma questions/règles en JSONB MVP ; moteur conditionnel avancé non implémenté.
- M4-V02 : workflow machine d'état stricte implémentée ; notifications non implémentées.
- M4-V03 : attachments chunked/reprise/antivirus/stockage objet réels non implémentés (MVP métadonnées).
- M4-V04 : sync batch idempotent OK ; gestion média offline complète/client purge non couverte backend.
- M4-V05 : import Excel/CSV collections non implémenté (stub explicite).
- M4-V06 : PWA/IndexedDB hors backend.
- Filtre `assignedToMe` GET /forms non implémenté MVP.
- OpenAPI N-09 détaillé M4, tests négatifs/RBAC/périmètre/séparation des tâches supplémentaires à ajouter.
