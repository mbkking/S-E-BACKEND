<!-- Document E8_MATRICE_PERMISSIONS.md du projet S&E. -->
# E8 — Matrice permissions Module 0 (état réel au 2026-12-05)

> **Statut** : MISE À JOUR — reflète le code et les seeds appliqués (V12, V13, V37, V49, V51). Les points marqués **À ARBITRER** ne sont pas des règles validées.
> **Date** : 2026-12-05
> **Sources** : `V12__seed_permissions.sql`, `V13__seed_system_roles.sql`, `V37__seed_m11_transversal_permissions.sql`, `V49__seed_share_and_erasure_permissions.sql`, `V51__restrict_admin_read_permissions.sql`, contrôleurs `@PreAuthorize`, `M0SocleSecurityIntegrationTest`, `MfaSecurityIntegrationTest`, `RbacSeedInvariantsTest`, `docs/adr/ADR-0026-sessions-revocables-et-moindre-privilege-admin.md`.
> **Règle** : l'autorisation serveur fait foi (`@PreAuthorize` + `ScopeGuard` + deny-by-default). Cette matrice est un support de recette, pas une source d'autorité indépendante.

## 1. Endpoints Module 0 et permission requise

| Endpoint | Méthode | Permission / condition | Notes |
|---|---:|---|---|
| `/api/v1/auth/login` | POST | Public | Throttling + lockout ; MFA ADMIN si configurée |
| `/api/v1/auth/refresh` | POST | Public (refresh valide) | Rotation à usage unique, détection de réutilisation |
| `/api/v1/auth/logout` | POST | Authentifié — **exempté du contrôle `sid`** | Idempotent : 2e appel = 200, audité `ALREADY_REVOKED` |
| `/api/v1/auth/me` | GET | Authentifié + session active | 401 si session révoquée/expirée |
| `/api/v1/auth/forgot-password` | POST | Public | Réponse neutre |
| `/api/v1/auth/reset-password` | POST | Public (token valide) | Usage unique |
| `/api/v1/auth/change-password` | POST | Authentifié + session active | Révoque les autres sessions |
| `/api/v1/auth/sessions` | GET | `session:read_own` | Aucun jeton/hash exposé ; `current` marqué |
| `/api/v1/auth/sessions/{sessionId}` | DELETE | `session:revoke_own` | 404 si session étrangère (anti-IDOR) |
| `/api/v1/auth/sessions/revoke-others` | POST | `session:revoke_own` | Garde la session appelante |
| `/api/v1/auth/sessions/revoke-all` | POST | `session:revoke_own` | Révoque aussi la session appelante |
| `/api/v1/auth/mfa/enroll` | POST | `mfa:manage_own` | — |
| `/api/v1/auth/mfa/verify` | POST | `mfa:manage_own` | 5 tentatives / 5 min → 429 |
| `/api/v1/auth/mfa/disable` | POST | `mfa:manage_own` | 5 tentatives / 5 min → 429 |
| `/api/v1/auth/mfa/status` | GET | `mfa:manage_own` | — |
| `/api/v1/users` | GET | `user:read` | Périmètre organisation |
| `/api/v1/users` | POST | `user:create` | MDP temporaire (B-04) |
| `/api/v1/users/{id}` | GET | `user:read` | 404 hors périmètre |
| `/api/v1/users/{id}` | PATCH | `user:update` | `active`/statut dans le body → 400 (B-08) |
| `/api/v1/users/{id}/activate` | POST | `user:activate` | Audit |
| `/api/v1/users/{id}/deactivate` | POST | `user:deactivate` | Révoque sessions ; pas de suppression physique |
| `/api/v1/users/{id}/unlock` | POST | `user:unlock` | Audit |
| `/api/v1/users/{id}/roles` | POST | `user:assign_role` | Dernier ADMIN protégé (B-10) → 409 |
| `/api/v1/users/{id}/roles/{assignmentId}` | DELETE | `user:revoke_role` | Dernier ADMIN protégé → 409 |
| `/api/v1/roles` | GET | `role:read` | — |
| `/api/v1/roles` | POST | `role:create` | Rôle non système |
| `/api/v1/roles/{id}` | GET | `role:read` | — |
| `/api/v1/roles/{id}` | PATCH | `role:update` | Rôle système protégé (B-07) |
| `/api/v1/roles/{id}/permissions` | PUT | `role:update_permissions` | Bump `authz_version` (N-06) |
| `/api/v1/permissions` | GET | `permission:read` | — |
| `/api/v1/audit`, `/api/v1/audit/{id}` | GET | `audit:read` | Lecture seule ; 404 inconnu |
| `/api/v1/referentials/**` (GET) | GET | `reference:read` | Lecture seule |
| `/api/v1/referentials/**` (POST/PATCH) | POST/PATCH | `reference:manage` | — |
| `/api/v1/privacy/erasure-requests` | GET/POST | `user:manage` | A1.7 |
| `/api/v1/privacy/erasure-requests/{id}/approve\|execute` | POST | `user:manage` | A1.7 |
| `/api/v1/delegations/**` | GET/POST/DELETE | `isAuthenticated()` seulement | **Écart** : aucune permission dédiée ni test d'intégration (M0-A3) |

## 2. Matrice rôles × permissions du socle (seeds appliqués)

Légende : ✓ accordé ; — absent ; suite module = permissions attribuées par les migrations du module concerné (M1, M8, M10…), hors périmètre de ce tableau.

| Permission | ADMIN | DIR | COORD | CP | SE | SUP | AGENT | FIN | BAIL |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| `user:read` / `user:create` / `user:update` | ✓ | — | — | — | — | — | — | — | — |
| `user:activate` / `user:deactivate` / `user:unlock` | ✓ | — | — | — | — | — | — | — | — |
| `user:assign_role` / `user:revoke_role` | ✓ | — | — | — | — | — | — | — | — |
| `user:manage` (V49) | ✓ | — | — | — | — | — | — | — | — |
| `role:read` / `role:create` / `role:update` / `role:update_permissions` | ✓ | — | — | — | — | — | — | — | — |
| `permission:read` | ✓ | — | — | — | — | — | — | — | — |
| `audit:read` | ✓ | **?** | — | — | — | — | — | — | — |
| `reference:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `reference:manage` | ✓ | — | — | — | — | — | — | — | — |
| `project:read_metadata` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | **?** (non accordé) |
| `project:manage` (V49) | ✓ | ✓ | ✓ | ✓ | — | — | — | — | — |
| `settings:read` / `settings:update` (V12) | ✓ | — | — | — | — | — | — | — | — |
| `setting:read` (V37) | ✓ | ✓ | — | ✓ | ✓ | — | — | — | — |
| `setting:update` (V37) | ✓ | — | — | — | — | — | — | — | — |
| `notification:read_own` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `session:read_own` / `session:revoke_own` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `mfa:manage_own` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `beneficiary:read` / `read_nominative` | **retiré (V51)** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |
| `household:read` / `read_nominative` | **retiré (V51)** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |
| `document:read` / `read_sensitive` / `download` | **retiré (V51)** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |

### 2.1 Portée ADMIN après V51 (B-09)

- **Retiré** : `beneficiary:read`, `beneficiary:read_nominative`, `household:read`, `household:read_nominative`, `document:read`, `document:read_sensitive`, `document:download`.
- **Conservé** (soumis à arbitrage) : écritures `beneficiary:*` (hors lecture), `household:*` (hors lecture), `intervention:*`, `document:create/update/archive/delete/integrity`, tous les `project:*`, `user:manage`, `audit:read`.
- **Invariant testé** : `ADMIN = catalogue − 7 permissions retirées` (`RbacSeedInvariantsTest`).

## 3. Points ouverts (À ARBITRER — ne pas lire comme validés)

1. **`project:read` / `project:manage` pour ADMIN** : B-09 cite les « détails des projets » ; M0-A1 (plus récent) a conservé `project:*`. Retirer ou documenter l'exception ?
2. **Écritures ADMIN** : `beneficiary:create/update/duplicate_check/duplicate_resolve`, `household:create/update/member_manage`, `document:create/update/...` renvoient des vues potentiellement nominatives. Faut-il aussi les retirer ?
3. **Masquage par défaut** des listes hors `read_nominative` (M8-V01) : non implémenté.
4. **Périmètre `audit:read`** : global plateforme ou restreint organisation/périmètre (ADR-0014, point 1) ? DIR doit-il l'avoir ?
5. **BAIL** : `reference:read` accordé par V13 ; `project:read_metadata` non accordé tant que le partage n'est pas défini.
6. **Délégations (`/api/v1/delegations`)** : simple authentification, pas de permission dédiée (M0-A3).
7. **Doublon `settings:*` (V12) / `setting:*` (V37)** : conservé et documenté (M0-A6).
8. **MFA** : secret TOTP stocké en clair (V48) ; `recovery_code_hashes` inutilisé ; forçage ADMIN dépend de `app.auth.mfa-admin-required`.
9. **`must_change_password`** : non forcé côté API (B-04).
10. **Secret DB par défaut** en clair (`DB_PASSWORD:mouba12345`) : à retirer pour tout environnement exposé.

## 4. Preuves de tests (exécutées le 2026-12-05)

Suite complète `.\mvnw.cmd -B verify` : **291 tests, 0 échec, BUILD SUCCESS**.

| Test | Ce qui est prouvé |
|---|---|
| `M0SocleSecurityIntegrationTest` (12) | Logout/revoke-all/expiration/désactivation ⇒ 401 immédiat ; `sid` étranger ⇒ 401 ; liste des sessions sans secret ; `revoke-others` ; DELETE ciblé idempotent ; DELETE étranger ⇒ 404 ; ADMIN 403 en lecture bénéficiaires/documents (écritures 201 conservées) ; 9 rôles sur `/me` et `/sessions`, `/users` réservé ADMIN. |
| `MfaSecurityIntegrationTest` (2) | MFA sans `mfa:manage_own` ⇒ 403 ; 6e vérification ⇒ 429. |
| `JwtAuthenticationFilterTest` (12) | Refus d'une session révoquée ; logout joignable malgré session révoquée ; versions/claims invalides. |
| `RbacSeedInvariantsTest` | ADMIN = catalogue − 7 ; aucun endpoint sensible sans permission. |
| `LogframeIntegrationTest` (6) | Non-régression M2 après le correctif de suppression d'un résultat et de ses hypothèses. |
