<!-- Document ADR-0026-sessions-revocables-et-moindre-privilege-admin.md du projet S&E. -->
# ADR-0026 — Sessions révocables, contrôle `sid` par requête et moindre privilège ADMIN

**Statut :** Accepté (arbitrages du 2026-12-05)  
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

### 5. Moindre privilège ADMIN : rôle strictement technique (V52, B-09)

Le rôle ADMIN est ramené à une **liste blanche technique** (34 permissions). Il ne porte plus **aucune** permission métier de lecture ni d'écriture sur les données de projet, activités, budgets, résultats, indicateurs, bénéficiaires, ménages, interventions ou documents.

Permissions conservées (whitelist V52) :

- Identité et sécurité : `user:*` (lecture, création, mise à jour, activation, désactivation, déverrouillage, affectation/retrait de rôle, `user:manage`), `role:*` (dont `role:update_permissions`), `permission:read`, `mfa:manage_own`, `session:read_own`, `session:revoke_own`.
- Configuration et référentiels : `setting:read`, `setting:update`, `settings:read`, `settings:update`, `reference:read`, `reference:manage`.
- Audit : `audit:read`, `audit:read_all` (cf. §8).
- Métadonnées projet non sensibles : `project:read_metadata` **uniquement** (`GET /api/v1/projects/metadata`, projection sans données métier).
- Services transversaux : `import:*` (`import:read`, `import:project`, `import:beneficiary`, `import:collections`, `import:indicator`), `export:read`, `notification:*`.

Retraits par rapport au seed initial :

- Lecture métier : `project:read`, `project:manage`, `project:create/update/submit/approve/close/suspend`, `activity:*`, `budget:*`, `result:*`, `indicator:*`, `logframe:*`, `execution:*`, `evaluation:*`, `risk:*`, `dashboard:*`, `report:*`, `form:*`, `submission:*`, `partner:*`.
- Bénéficiaires/ménages : toutes les permissions `beneficiary:*`, `household:*` (lecture **et** écriture, cf. §6).
- Documents : toutes les permissions `document:*` (lecture, écriture, téléchargement, intégrité).

- Invariant de test : `ADMIN ⊆ whitelist technique` et `ADMIN ∩ permissions métier = ∅` (`RbacSeedInvariantsTest`).
- Les tests métier qui s'appuyaient sur ADMIN ont été migrés vers un **utilisateur opérationnel multi-rôles** (`DIR, COORD, CP, SE, SUP, AGENT, FIN`), afin de ne pas confondre tests métier et tests d'administration.

### 6. Écritures ADMIN retirées et masquage nominatif (M8-V01)

- **Aucune** écriture ADMIN sur `beneficiary`, `household`, `intervention` ni `document` : les permissions `create/update/delete` correspondantes ne sont plus accordées. Aucun accès indirect (import, export, tableau de bord) ne réintroduit ces écritures.
- **Masquage backend** : en l'absence de `beneficiary:read_nominative` / `household:read_nominative`, toutes les réponses (listes, recherches, détails, historiques, exports, tableaux de bord et réponses indirectes) renvoient des champs **non nominatifs** ; les valeurs nominatives sont remplacées par `***` et les champs sensibles (téléphone, etc.) ne sont pas exposés. Le masquage est appliqué côté service, pas côté client.
- Les endpoints de détail/historique `GET /beneficiaries/{id}`, `GET /beneficiaries/{id}/history`, `GET /households/{id}`, `GET /households/{id}/history` exigent désormais `beneficiary:read` / `household:read` (et non plus `*_read_nominative`) : la lecture non nominative est possible, la lecture nominative reste conditionnée par la permission dédiée.
- Le contrôle d'organisation s'applique en complément (un utilisateur ne lit que les données de son organisation).

### 7. `must_change_password` (B-04)

- Tant que `must_change_password = true`, le filtre JWT bloque **toute** route métier et d'administration avec **403 `PASSWORD_CHANGE_REQUIRED`**.
- Routes autorisées pendant le blocage : `POST /api/v1/auth/change-password`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me` (indispensables au changement de mot de passe et à la déconnexion).
- Après un changement réussi : le flag passe à `false`, `password_changed_at` est enregistré, les tentatives échouées/lock sont réinitialisées, et le **cache d'autorisation est invalidé** (`PermissionEvaluator.invalidate`) pour que le déblocage soit immédiat. Les autres sessions/tokens sont révoqués conformément à la politique N-03 (la session courante est conservée).

### 8. Secrets, TOTP et codes de secours

- **Aucun mot de passe de base de données par défaut** : `spring.datasource.password` vaut `${DB_PASSWORD:}`. Un `ProductionSecretValidator` refuse le démarrage en profil `prod` si `DB_PASSWORD` est vide ou égal à la valeur de développement historique, ou si la clé TOTP est absente.
- **Graine TOTP chiffrée** : `SecretCipher` (AES-GCM, clé `app.security.totp-key` / `TOTP_ENCRYPTION_KEY`, ≥ 32 octets) chiffre la graine avant stockage (`enc:v1:`). La clé est hors base et obligatoire en production ; hors production, une clé dérivée de développement est utilisée avec un avertissement explicite. La graine n'est **jamais** journalisée ni renvoyée après l'enrôlement.
- **Codes de secours** : 8 codes générés à l'enrôlement, stockés **hachés** (`recovery_code_hashes`, SHA-256). Chaque code est à **usage unique** : il est retiré des hashes dès sa consommation ; un code déjà utilisé est refusé. La connexion accepte un code TOTP **ou** un code de secours non consommé.

### 9. Audit par organisation, BAIL et délégations

- **Audit** : ADMIN dispose de `audit:read_all` (lecture globale technique). DIR dispose de `audit:read`, **filtré sur sa propre organisation**. `audit_events.organization_id` est ajoutée (backfill + index) pour porter ce périmètre ; les accès interorganisations sont testés (un DIR ne voit pas et n'obtient pas le détail des événements d'une autre organisation : liste vide / 404). Les événements sont **immuables** : `update`/`delete` sont refusés par les triggers (V11), ADMIN compris.
- **BAIL** : conserve `reference:read` **uniquement**. Aucun accès projet (ni `project:read`, ni `project:read_metadata`) tant que le partage inter-organisations A1.2 n'est pas défini.
- **Délégations d'approbation** : reportées en **P1**. Le service est désactivé par `app.features.delegations-enabled=false` ; les endpoints renvoient **501 `NOT_IMPLEMENTED`**. Aucune permission de délégation n'est active.
- Doublon `settings:*` / `setting:*` : conservé et documenté (M0-A6), les deux familles restant réservées à l'administration technique.

## Conséquences

- Une révocation (logout, retrait de session, désactivation) est effective **immédiatement** sur les access tokens, sans attendre les 15 minutes.
- Le logout conserve son contrat idempotent documenté.
- ADMIN est strictement technique : il ne peut ni lire ni écrire les données métier nominatives ou documentaires ; il conserve les métadonnées projet non sensibles, l'administration des comptes, la configuration, les référentiels et l'audit global.
- Les tests métier utilisent désormais un utilisateur opérationnel multi-rôles ; les tests d'administration et de sécurité vérifient explicitement les refus ADMIN (403/404).
- `must_change_password` est réellement appliqué côté API ; le changement de mot de passe débloque immédiatement l'accès.
- Les secrets sensibles ne partent plus en production avec des valeurs par défaut ; la graine TOTP est chiffrée et les codes de secours sont à usage unique.
- Un correctif M2 latent a été révélé par le contrôle de session : `deleteResult` laissait des hypothèses gérées référencer un résultat supprimé ; la suppression explicite des hypothèses aligne le code sur le `ON DELETE CASCADE` du schéma.

## Alternatives écartées

- **Dépendre uniquement de la durée courte du jeton** : une révocation resterait différée jusqu'à 15 min, contraire au besoin métier.
- **Liste de révocation par `jti`** : état et purge supplémentaires, sans avantage par rapport au `sid` déjà présent dans le jeton.
- **Mettre le contrôle de session en cache** : contraire à l'exigence de révocation immédiate.
- **Conserver à ADMIN des permissions métier de lecture « pratiques »** : contraire à B-09 ; le masquage applicatif et `project:read_metadata` couvrent les besoins légitimes d'administration.
- **Stocker la graine TOTP en clair** : compromission immédiate en cas de fuite de la base ; le chiffrement applicatif avec clé hors base est retenu.
- **Codes de secours réutilisables** : élargit la fenêtre d'attaque ; l'usage unique est retenu.

## Arbitrages résolus (2026-12-05)

1. **ADMIN / projets** : `project:read_metadata` uniquement ; aucun accès métier projet/activités/budgets/résultats/indicateurs/bénéficiaires/documents.
2. **Écritures ADMIN** : aucun `create/update/delete` bénéficiaire, ménage, document ; aucun accès indirect.
3. **Masquage M8-V01** : sans `read_nominative`, les réponses sont non nominatives ; masquage assuré par le backend.
4. **Audit** : `audit:read_all` (ADMIN, global) ; `audit:read` (DIR, limité à son organisation) ; événements immuables.
5. **`must_change_password`** : blocage 403 des routes métier/administration tant que vrai ; changement de mot de passe et déconnexion autorisés ; flag remis à `false` après succès.
6. **Secrets** : pas de mot de passe DB par défaut en production, garde au démarrage, TOTP chiffré avec clé hors base, codes de secours hachés et à usage unique.
7. **BAIL** : `reference:read` uniquement ; aucun accès projet tant que le partage A1.2 n'est pas défini.
8. **Délégations** : reportées en P1 ; aucune permission active ; endpoints en 501.
