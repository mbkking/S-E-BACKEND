<!-- Document E8_MATRICE_PERMISSIONS.md du projet S&E. -->
# E8 — Matrice permissions Module 0 (état réel au 2026-12-05)

> **Statut** : MISE À JOUR — reflète le code et les seeds appliqués (V12, V13, V37, V49, V51, **V52**). Les 8 arbitrages de finalisation du Module 0 sont appliqués et validés.
> **Date** : 2026-12-05
> **Sources** : `V12__seed_permissions.sql`, `V13__seed_system_roles.sql`, `V37__seed_m11_transversal_permissions.sql`, `V49__seed_share_and_erasure_permissions.sql`, `V51__restrict_admin_read_permissions.sql`, `V52__module0_arbitrations_scope.sql`, contrôleurs `@PreAuthorize`, `M0SocleSecurityIntegrationTest`, `Module0ArbitrationsIntegrationTest`, `MfaIntegrationTest`, `RbacSeedInvariantsTest`, `docs/adr/ADR-0026-sessions-revocables-et-moindre-privilege-admin.md`.
> **Règle** : l'autorisation serveur fait foi (`@PreAuthorize` + `ScopeGuard` + deny-by-default). Cette matrice est un support de recette, pas une source d'autorité indépendante.

## 1. Endpoints Module 0 et permission requise

| Endpoint | Méthode | Permission / condition | Notes |
|---|---|---:|---|
| `/api/v1/auth/login` | POST | Public | Throttling + lockout ; MFA ADMIN si configurée ; code TOTP **ou** code de secours |
| `/api/v1/auth/refresh` | POST | Public (refresh valide) | Rotation à usage unique, détection de réutilisation |
| `/api/v1/auth/logout` | POST | Authentifié — **exempté du contrôle `sid`** et du blocage `must_change_password` | Idempotent : 2e appel = 200, audité `ALREADY_REVOKED` |
| `/api/v1/auth/me` | GET | Authentifié + session active | 401 si session révoquée/expirée |
| `/api/v1/auth/forgot-password` | POST | Public | Réponse neutre |
| `/api/v1/auth/reset-password` | POST | Public (token valide) | Usage unique |
| `/api/v1/auth/change-password` | POST | Authentifié + session active — **autorisé même si `must_change_password`** | Révoque les autres sessions ; remet le flag à `false` |
| `/api/v1/auth/sessions` | GET | `session:read_own` | Aucun jeton/hash exposé ; `current` marqué |
| `/api/v1/auth/sessions/{sessionId}` | DELETE | `session:revoke_own` | 404 si session étrangère (anti-IDOR) |
| `/api/v1/auth/sessions/revoke-others` | POST | `session:revoke_own` | Garde la session appelante |
| `/api/v1/auth/sessions/revoke-all` | POST | `session:revoke_own` | Révoque aussi la session appelante |
| `/api/v1/auth/mfa/enroll` | POST | `mfa:manage_own` | Renvoie secret **une fois** + 8 codes de secours |
| `/api/v1/auth/mfa/verify` | POST | `mfa:manage_own` | 5 tentatives / 5 min → 429 |
| `/api/v1/auth/mfa/disable` | POST | `mfa:manage_own` | 5 tentatives / 5 min → 429 |
| `/api/v1/auth/mfa/status` | GET | `mfa:manage_own` | — |
| `/api/v1/users` | GET | `user:read` | Périmètre organisation |
| `/api/v1/users` | POST | `user:create` | MDP temporaire + `must_change_password=true` (B-04) |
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
| `/api/v1/audit`, `/api/v1/audit/{id}` | GET | `audit:read_all` (global) ou `audit:read` (filtré organisation) | Lecture seule ; DIR limité à son organisation ; 404 hors périmètre ; immuable |
| `/api/v1/referentials/**` (GET) | GET | `reference:read` | Lecture seule |
| `/api/v1/referentials/**` (POST/PATCH) | POST/PATCH | `reference:manage` | — |
| `/api/v1/privacy/erasure-requests` | GET/POST | `user:manage` | A1.7 |
| `/api/v1/privacy/erasure-requests/{id}/approve\|execute` | POST | `user:manage` | A1.7 |
| `/api/v1/projects/metadata` | GET | `project:read_metadata` | Projection non métier ; **seul accès projet ADMIN** |
| `/api/v1/delegations/**` | GET/POST/DELETE | `isAuthenticated()` mais **désactivé** | **501 `NOT_IMPLEMENTED`** (reporté P1, arbitrage 8) |
| `/api/v1/beneficiaries`, `/households` (détails/listes) | GET | `beneficiary:read` / `household:read` | Masquage `***` sans `*_read_nominative` (M8-V01) |
| `/api/v1/beneficiaries`, `/households` (écritures) | POST/PATCH/DELETE | `beneficiary:*` / `household:*` d'écriture | **Aucun accès ADMIN** ; utilisateurs opérationnels uniquement |

## 2. Matrice rôles × permissions du socle (seeds appliqués)

Légende : ✓ accordé ; — absent ; suite module = permissions attribuées par les migrations du module concerné (M1, M8, M10…), hors périmètre de ce tableau. **ADMIN est strictement technique** : aucune permission métier projet/bénéficiaire/ménage/document.

| Permission | ADMIN | DIR | COORD | CP | SE | SUP | AGENT | FIN | BAIL |
|---|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|:-:|
| `user:read` / `user:create` / `user:update` | ✓ | — | — | — | — | — | — | — | — |
| `user:activate` / `user:deactivate` / `user:unlock` | ✓ | — | — | — | — | — | — | — | — |
| `user:assign_role` / `user:revoke_role` | ✓ | — | — | — | — | — | — | — | — |
| `user:manage` (V49) | ✓ | — | — | — | — | — | — | — | — |
| `role:read` / `role:create` / `role:update` / `role:update_permissions` | ✓ | — | — | — | — | — | — | — | — |
| `permission:read` | ✓ | — | — | — | — | — | — | — | — |
| `audit:read` | ✓ | ✓ (organisation) | — | — | — | — | — | — | — |
| `audit:read_all` (V52) | ✓ (global) | — | — | — | — | — | — | — | — |
| `reference:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `reference:manage` | ✓ | — | — | — | — | — | — | — | — |
| `project:read_metadata` | ✓ (seul droit projet) | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | **—** |
| `project:read` / `project:manage` | **—** | ✓ | ✓ | ✓ | ✓ (read) | ✓ (read) | ✓ (read) | ✓ (read) | **—** |
| `settings:read` / `settings:update` (V12) | ✓ | — | — | — | — | — | — | — | — |
| `setting:read` (V37) | ✓ | ✓ | — | ✓ | ✓ | — | — | — | — |
| `setting:update` (V37) | ✓ | — | — | — | — | — | — | — | — |
| `notification:read_own` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `session:read_own` / `session:revoke_own` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `mfa:manage_own` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `beneficiary:read` / `read_nominative` | **—** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |
| `household:read` / `read_nominative` | **—** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |
| `document:read` / `read_sensitive` / `download` | **—** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |
| `beneficiary:*` / `household:*` (écritures) | **—** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |
| `intervention:*` | **—** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |
| `document:*` (écritures) | **—** | suite module | suite module | suite module | suite module | suite module | suite module | suite module | suite module |

### 2.1 Portée ADMIN après V52 (B-09, arbitrages 1-2)

- **Liste blanche technique (34 permissions)** : `user:*`, `role:*`, `permission:read`, `setting:read/update`, `settings:read/update`, `reference:read/manage`, `audit:read`, `audit:read_all`, `project:read_metadata`, `import:*`, `export:read`, `notification:*`, `session:*_own`, `mfa:manage_own`.
- **Aucun accès métier** : pas de `project:read/manage`, activités, budgets, résultats, indicateurs, bénéficiaires, ménages, interventions, documents, tableaux de bord, rapports. Aucune écriture bénéficiaire/ménage/document, ni directement ni indirectement.
- **Invariants testés** : `ADMIN ⊆ whitelist technique` et `ADMIN ∩ permissions métier = ∅` (`RbacSeedInvariantsTest`) ; refus 403/404 vérifiés (`M0SocleSecurityIntegrationTest`, `Module0ArbitrationsIntegrationTest`).

## 3. Arbitrages appliqués (2026-12-05)

1. **ADMIN / projets** : `project:read_metadata` uniquement (`GET /api/v1/projects/metadata`) ; aucun accès métier projet/activités/budgets/résultats/indicateurs/bénéficiaires/documents.
2. **Écritures ADMIN** : aucun `create/update/delete` bénéficiaire, ménage, document ; aucun accès indirect.
3. **Masquage M8-V01** : sans `read_nominative`, listes/recherches/détails/exports/tableaux de bord et réponses indirectes renvoient des champs non nominatifs (`***`) ; masquage backend.
4. **Audit** : `audit:read_all` (ADMIN, global) ; `audit:read` (DIR, limité à son organisation) ; accès interorganisations refusés (liste vide / 404) ; événements immuables (triggers V11).
5. **`must_change_password`** : blocage 403 `PASSWORD_CHANGE_REQUIRED` des routes métier/administration ; seules `change-password`, `logout` et `me` restent accessibles ; flag remis à `false` + `password_changed_at` après succès ; cache d'autorisation invalidé.
6. **Secrets** : `DB_PASSWORD` sans valeur par défaut ; démarrage `prod` refusé si secret absent/dangereux ; TOTP chiffré (AES-GCM, clé hors base) ; codes de secours hachés, usage unique, invalidés après consommation.
7. **BAIL** : `reference:read` uniquement ; aucun accès projet tant que le partage A1.2 n'est pas défini.
8. **Délégations** : reportées P1 ; aucune permission active ; endpoints en 501 `NOT_IMPLEMENTED`.
- Doublon `settings:*` (V12) / `setting:*` (V37) : conservé et documenté (M0-A6), réservé à l'administration technique.

## 4. Preuves de tests (exécutées le 2026-12-05)

Suite complète `.\mvnw.cmd -B verify` : **301 tests, 0 échec, BUILD SUCCESS**.

| Test | Ce qui est prouvé |
|---|---|
| `M0SocleSecurityIntegrationTest` | Logout/revoke-all/expiration/désactivation ⇒ 401 immédiat ; `sid` étranger ⇒ 401 ; liste des sessions sans secret ; `revoke-others` ; DELETE ciblé idempotent ; DELETE étranger ⇒ 404 ; ADMIN 403 en lecture **et en écriture** bénéficiaires/documents ; 9 rôles sur `/me` et `/sessions` ; `/users` réservé ADMIN. |
| `Module0ArbitrationsIntegrationTest` (9) | ADMIN `project:read_metadata` OK mais `GET/POST /projects` 403 ; BAIL sans projet ; masquage M8 détail/liste ; `must_change_password` 403 puis déblocage ; audit DIR cloisonné / ADMIN global ; audit immuable (update/delete refusés) ; délégations 501 ; TOTP chiffré + code de secours usage unique. |
| `MfaIntegrationTest` | Enrôlement TOTP, vérification, connexion avec `mfaCode`. |
| `MfaSecurityIntegrationTest` (2) | MFA sans `mfa:manage_own` ⇒ 403 ; 6e vérification ⇒ 429. |
| `JwtAuthenticationFilterTest` (12) | Refus d'une session révoquée ; logout joignable malgré session révoquée ; versions/claims invalides ; blocage `must_change_password`. |
| `RbacSeedInvariantsTest` | ADMIN ⊆ whitelist technique et ∩ métier = ∅ ; DIR `audit:read` sans `audit:read_all` ; BAIL sans permission projet ; aucun endpoint sensible sans permission. |
| `ReferenceDataSeedIntegrationTest` | V52 appliquée ; DIR audit organisation ; BAIL sans projet. |
| `FlywayMigrationIntegrationTest` / `SeBackendApplicationTests` | 52 migrations appliquées, schéma validé. |
| `LogframeIntegrationTest` (6) | Non-régression M2 après le correctif de suppression d'un résultat et de ses hypothèses. |
