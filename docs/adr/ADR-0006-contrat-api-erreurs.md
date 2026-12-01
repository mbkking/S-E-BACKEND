<!-- Document ADR-0006-contrat-api-erreurs.md du projet S&E. -->
# ADR-0006 — Contrat API commun : enveloppe, pagination et erreurs RFC 9457

**Statut :** Accepté (validé le 2026-11-30 — décisions C-02, C-09, C-11, B-12)
**Date :** 2026-11-30
**Sources :** Catalogue p. 3–4 §0.1–0.3 et p. 42 ; Cahier NFR-SEC-04 p. 9, p. 51.

## Contexte

Tous les modules doivent exposer des réponses et des erreurs homogènes, exploitables par le front et par les tests, sans fuite d'information interne.

## Décision

- Préfixe **`/api/v1`** pour tous les endpoints métier et d'administration.
- Succès : enveloppe `{ "data": ..., "meta": { "requestId", "timestamp", ... } }`.
- Listes : `data.content`, `meta.page` (0-based), `size` (défaut 20, plafond 100), `totalElements`, `totalPages`, `sort`. Tri limité à une **liste blanche** par ressource ; tri invalide ⇒ 400.
- Erreurs : **RFC 9457** (`application/problem+json`) enrichi de `code` applicatif, `requestId`, `timestamp` et `fieldErrors` pour la validation. Aucun détail interne sur 500.
- Codes HTTP : 200, 201, 202, 204, 400, 401, 403, 404, 409, 413, 415, 429, 500 ; mapping centralisé.
- `requestId` généré par requête ; `X-Correlation-Id` accepté et propagé (logs, audit, jobs).
- Horodatage serveur **UTC**, sérialisation ISO-8601 (`Z`), `timestamptz` en base, `Clock` injecté.
- Anti-énumération : 403 pour un droit manquant sur une ressource connue ; 404 pour une ressource inexistante ou hors périmètre.
- Verrouillage optimiste : `version` dans les DTO et support `If-Match` ; conflit ⇒ 409.

## Conséquences

- Contrats stables, testables et documentés dans OpenAPI (chaque endpoint : résumé, paramètres, schémas, codes, permissions, exemples).
- Le front doit gérer l'enveloppe et les `problem+json`.
- La politique 403/404 doit être appliquée de façon cohérente pour éviter les fuites.

## Alternatives écartées

- Réponses nues par ressource : incohérence et duplication de la pagination.
- Erreurs maison hors RFC 9457 : moins interopérables, plus difficiles à normaliser.
