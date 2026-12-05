<!-- Document ADR-0026-sessions-revocables-et-moindre-privilege-admin.md du projet S&E. -->
# ADR-0026 — Sessions révocables, contrôle `sid` par requête et moindre privilège ADMIN

**Statut :** Proposé — à valider (2026-12-05)
**Date :** 2026-12-05
**Sources :** B-05, B-06, B-09, N-02, N-03, N-06 ; ADR-0004 (jetons/sessions), ADR-0012 (autorisation), ADR-0013 (administration), ADR-0014 (audit) ; `docs/cadrage/MODULE_0_CADRAGE.md` §2.3, §3.2, §5.4 ; M0-A1/A2, M0-A6 ; Catalogue p. 5 et p. 7.

## Contexte

L'access token JWT est volontairement court (15 min) et sans état (ADR-0004). La révocation d'une session (`logout`, `revoke-all`, désactivation d'un compte) n'agissait jusqu'ici que sur le refresh token : un access token volé restait utilisable jusqu'à son expiration. Le contrat d'API documente pourtant une déconnexion effective, et A-12 demande une gestion des sessions actives par l'utilisateur.

Par ailleurs, le seed initial accordait à ADMIN **toutes** les permissions, y compris les lectures nominatives bénéficiaires/ménages et le contenu documentaire. B-09 impose que l'administration technique n'obtienne pas automatiquement l'accès aux données métier nominatives.

Enfin, les endpoints MFA étaient seulement « authentifiés » (`isAuthenticated()`), sans permission dédiée ni limitation de débit.

## Décision

### 1. Contrôle de session à chaque requête authentifiée

- Le filtre JWT lit le claim `sid` et appelle `PermissionEvaluator.isSessionActive(userId, sessionId)`.
- La vérification impose : session existante, **appartenant à l'utilisateur du jeton**, `revoked_at IS NULL`, `expires_at > now`. Elle n'est **pas mise en cache** (une révocation doit être visible immédiatement).
- Toute anomalie (session absente, révoquée, expirée, étrangère) ou échec de la vérification (base indisponible) ⇒ **401 UNAUTHENTICATED** (refus par défaut).
- Coût : une lecture SQL supplémentaire par requête authentifiée (index sur `auth_sessions.id`).

### 2. Exception explicite : `POST /api/v1/auth/logout`

- Le contrat d'API garantit une déconnexion **idempotente** : un second appel avec le même access token renvoie 200. L'URI de logout est donc exemptée du contrôle de session ; l'action reste auditée (`AUTH_LOGOUT` ou raison `ALREADY_REVOKED`).
- Toutes les autres routes, y compris `GET /auth/me`, exigent une session active.

### 3. Gestion des sessions (A-12)

- `GET /api/v1/auth/sessions` (`session:read_own`) : sessions actives de l'utilisateur, `current=true` pour la session appelante, **aucun jeton ni hash** exposé.
- `DELETE /api/v1/auth/sessions/{sessionId}` (`session:revoke_own`) : 404 si la session est inconnue ou appartient à un autre utilisateur (anti-IDOR) ; réponse `{"revoked": boolean}` ; un second appel est idempotent au niveau données.
- `POST /api/v1/auth/sessions/revoke-others` (`session:revoke_own`) : révoque toutes les sessions sauf la session appelante.
- `POST /api/v1/auth/sessions/revoke-all` exige désormais `session:revoke_own` (et non plus la simple authentification).
- Audits : `AUTH_SESSION_REVOKED` (raison `USER_REVOKED`), `ALREADY_REVOKED` pour une cible déjà révoquée.

### 4. Durcissement MFA

- Les quatre endpoints `/api/v1/auth/mfa/**` exigent `mfa:manage_own`.
- `verify` et `disable` sont limités à **5 tentatives / 5 minutes** par utilisateur + IP (`app.auth.mfa`), réponse 429 au-delà.
- Les échecs sont audités (`MFA_VERIFY_FAILED`, `MFA_DISABLE_FAILED`, raison `INVALID_CODE`).

### 5. Moindre privilège ADMIN (V51, B-09)

Retrait des permissions de **lecture** suivantes du rôle ADMIN :

- `beneficiary:read`, `beneficiary:read_nominative`
- `household:read`, `household:read_nominative`
- `document:read`, `document:read_sensitive`, `document:download`

Justification de l'extension aux permissions de liste : `GET /beneficiaries` et `GET /households` renvoient aujourd'hui des champs nominatifs sans masquage ; les conserver aurait maintenu un contournement direct de B-09.

Sont **conservées** (soumises à validation) : les écritures `beneficiary:*` (hors lecture), `household:*` (hors lecture), `intervention:*`, `document:create/update/archive/delete/integrity`, tous les `project:*`, `user:manage`, `audit:read`.

- Invariant de test : `ADMIN = catalogue − 7 permissions retirées` (`RbacSeedInvariantsTest`).

## Conséquences

- Une révocation (logout, retrait de session, désactivation) est effective **immédiatement** sur les access tokens, sans attendre les 15 minutes.
- Le logout conserve son contrat idempotent documenté.
- ADMIN perd l'accès en lecture aux données nominatives et aux documents ; les écrans d'administration qui s'appuyaient dessus doivent être revus.
- Les tests d'intégration qui utilisaient ADMIN pour lire des bénéficiaires/documents ont été adaptés (rôle métier ajouté).
- Un correctif M2 latent a été révélé par le contrôle de session : `deleteResult` laissait des hypothèses gérées référencer un résultat supprimé ; la suppression explicite des hypothèses aligne le code sur le `ON DELETE CASCADE` du schéma.

## Alternatives écartées

- **Dépendre uniquement de la durée courte du jeton** : une révocation resterait différée jusqu'à 15 min, contraire au besoin métier.
- **Liste de révocation par `jti`** : état et purge supplémentaires, sans avantage par rapport au `sid` déjà présent dans le jeton.
- **Mettre le contrôle de session en cache** : contraire à l'exigence de révocation immédiate.
- **Accorder à ADMIN les permissions de liste sans lecture nominative** : impossible sans masquage par défaut des DTO (voir points ouverts).

## Points à confirmer (À VALIDER)

1. **Périmètre ADMIN sur les projets** : B-09 cite les « détails des projets » ; M0-A1 a conservé `project:read`/`project:manage` à ADMIN (décision plus récente). Faut-il les retirer ou les documenter comme exception ?
2. **Écritures ADMIN** : `beneficiary:create/update/duplicate_check/duplicate_resolve`, `household:create/update/member_manage`, `document:create/update/...` renvoient des vues potentiellement nominatives. Les retirer aussi ?
3. **Masquage par défaut** (M8-V01) des listes hors `read_nominative` : non implémenté ; condition pour accorder un jour `beneficiary:read`/`household:read` à ADMIN.
4. **Périmètre de lecture du journal d'audit** : global plateforme ou restreint à l'organisation/périmètre (ADR-0014, point 1) ?
5. **`must_change_password`** : non forcé côté API (B-04) ; à arbitrer.
6. **Secrets** : mot de passe de base par défaut en clair (`DB_PASSWORD:mouba12345`) et secret TOTP stocké en clair (V48) ; `recovery_code_hashes` inutilisé.
7. **BAIL** : `reference:read` accordé par V13 alors que le partage de projet n'est pas défini.
8. **Doublon `settings:*` / `setting:*`** conservé conformément à M0-A6 (« conserver + documenter »).
