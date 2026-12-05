<!-- Document E8_RECETTE_INVENTAIRE.md du projet S&E. -->
# E8 — Inventaire de recette (Module 0)

**Statut** : TESTÉ — contrôles locaux livrés ; résidus CI/recette/env acceptés par validation utilisateur 2026-12-01 ; socle M0 finalisé le 2026-12-05 (8 arbitrages appliqués, V52)
**Date** : 2026-12-05
**Sources** : `docs/cadrage/MODULE_0_CADRAGE.md` §8/§9, `SUIVI_AVANCEMENT.md` §8/§9/§10, code `src/main/java/**/api/*Controller.java`.

## 0. Livrables E8

- `docs/recette/E8_RECETTE_INVENTAIRE.md` — inventaire et statut recette.
- `docs/recette/E8_ASVS_API_TOP10_CHECKLIST.md` — checklist ASVS/API Top 10 ciblée, preuves, gaps.
- `docs/recette/E8_MATRICE_PERMISSIONS.md` — matrice permissions (état réel V52, arbitrages résolus).
- `docs/recette/E8_BACKUP_RESTORE_RUNBOOK.md` — runbook backup/restore PostgreSQL (preuve à exécuter).

## 1. Inventaire endpoints × OpenAPI × tests (heuristique)

> Colonne « Référence test » = détection heuristique par présence du chemin dans `src/test/java`. Elle ne prouve pas la couverture de tous les cas (401/403/404/409, validation, audit). À compléter par la revue des cas de recette §9 du cadrage.

| Méthode | Chemin | Contrôleur | OpenAPI `@Operation` | Référence test (heuristique) |
|---|---|---|:---:|:---:|
| GET | `/api/v1/health` | `HealthController` | oui | oui |
| GET | `/api/v1/projects/metadata` | `ProjectController` | oui | oui |
| GET | `/api/v1/audit` | `AuditController` | oui | oui |
| GET | `/api/v1/audit/{eventId}` | `AuditController` | oui | oui |
| POST | `/api/v1/auth/login` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/refresh` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/logout` | `AuthController` | oui | oui |
| GET | `/api/v1/auth/me` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/forgot-password` | `PasswordController` | oui | oui |
| POST | `/api/v1/auth/reset-password` | `PasswordController` | oui | oui |
| POST | `/api/v1/auth/change-password` | `PasswordController` | oui | oui |
| GET | `/api/v1/auth/sessions` | `AuthController` | oui | oui |
| DELETE | `/api/v1/auth/sessions/{sessionId}` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/sessions/revoke-others` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/sessions/revoke-all` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/mfa/enroll` | `MfaController` | oui | oui |
| POST | `/api/v1/auth/mfa/verify` | `MfaController` | oui | oui |
| POST | `/api/v1/auth/mfa/disable` | `MfaController` | oui | oui |
| GET | `/api/v1/auth/mfa/status` | `MfaController` | oui | oui |
| GET | `/api/v1/permissions` | `PermissionController` | oui | oui |
| GET | `/api/v1/roles` | `RoleController` | oui | oui |
| POST | `/api/v1/roles` | `RoleController` | oui | oui |
| GET | `/api/v1/roles/{roleId}` | `RoleController` | oui | oui |
| PATCH | `/api/v1/roles/{roleId}` | `RoleController` | oui | oui |
| PUT | `/api/v1/roles/{roleId}/permissions` | `RoleController` | oui | oui |
| GET | `/api/v1/users` | `UserAdministrationController` | oui | oui |
| POST | `/api/v1/users` | `UserAdministrationController` | oui | oui |
| GET | `/api/v1/users/{userId}` | `UserAdministrationController` | oui | oui |
| PATCH | `/api/v1/users/{userId}` | `UserAdministrationController` | oui | oui |
| POST | `/api/v1/users/{userId}/activate` | `UserAdministrationController` | oui | oui |
| POST | `/api/v1/users/{userId}/deactivate` | `UserAdministrationController` | oui | oui |
| POST | `/api/v1/users/{userId}/unlock` | `UserAdministrationController` | oui | oui |
| POST | `/api/v1/users/{userId}/roles` | `UserAdministrationController` | oui | oui |
| DELETE | `/api/v1/users/{userId}/roles/{assignmentId}` | `UserAdministrationController` | oui | oui |
| GET | `/api/v1/privacy/erasure-requests` | `ErasureController` | oui | oui |
| POST | `/api/v1/privacy/erasure-requests` | `ErasureController` | oui | oui |
| POST | `/api/v1/privacy/erasure-requests/{id}/approve` | `ErasureController` | oui | oui |
| POST | `/api/v1/privacy/erasure-requests/{id}/execute` | `ErasureController` | oui | oui |
| GET | `/api/v1/delegations/mine` | `ApprovalDelegationController` | oui | partiel |
| POST | `/api/v1/delegations` | `ApprovalDelegationController` | oui | partiel |
| DELETE | `/api/v1/delegations/{delegationId}` | `ApprovalDelegationController` | oui | partiel |

**Total** : 40 endpoints applicatifs listés (socle). Les 16 routes `/api/v1/referentials/**` (8 lectures `reference:read`, 8 écritures `reference:manage`) sont couvertes par `ReferentialIntegrationTest` mais ne sont pas détaillées ligne à ligne ici. Actuator est géré par configuration Spring (`management.*`), hors inventaire contrôleurs métier.

## 2. Couverture (E8)

- JaCoCo `0.8.14` ajouté au `pom.xml` (prepare-agent + report en phase `verify`).
- Rapport attendu : `target/site/jacoco/index.html` après `mvnw verify`.
- Seuils/porte qualité : À DÉFINIR (E8).

## 3. Contrôles recette (état)

- [x] Inventaire endpoints/OpenAPI/tests (heuristique) — 41 endpoints, tous annotés `@Operation`, tous référencés en tests (heuristique).
- [x] Couverture instrumentée — JaCoCo 0.8.14, rapport `target/site/jacoco/index.html`.
- [x] Vérification locale ciblée — dernier `mvnw.cmd -B verify` complet : **301 tests, 0 échec, BUILD SUCCESS** (2026-12-05). Socle : `M0SocleSecurityIntegrationTest`, `Module0ArbitrationsIntegrationTest` 9/9, `MfaIntegrationTest`, `MfaSecurityIntegrationTest` 2/2, `JwtAuthenticationFilterTest` 12/12.
- [x] Révocation immédiate des access tokens — contrôle `sid` par requête, logout idempotent exempté, 401 après logout/revoke/désactivation (tests `M0SocleSecurityIntegrationTest`).
- [x] Gestion des sessions (A-12) — liste sans secret, révocation ciblée anti-IDOR (404), `revoke-others`/`revoke-all`.
- [x] Durcissement MFA — permission `mfa:manage_own` + limitation 5/5 min (403/429 testés) ; secret TOTP chiffré ; codes de secours à usage unique.
- [x] Moindre privilège ADMIN (B-09) — V52 : ADMIN strictement technique, `project:read_metadata` seul accès projet, aucune écriture métier ; invariants RBAC testés.
- [x] Masquage M8-V01 — sans `read_nominative`, détails/listes renvoient `***` ; testé (`Module0ArbitrationsIntegrationTest`).
- [x] `must_change_password` (B-04) — 403 `PASSWORD_CHANGE_REQUIRED`, déblocage après changement ; testé.
- [x] Audit par organisation — ADMIN global (`audit:read_all`), DIR limité à son organisation (`audit:read`), accès croisé refusé, événements immuables ; testé.
- [x] Secrets et production — `DB_PASSWORD` sans défaut, `ProductionSecretValidator`, clé TOTP obligatoire en `prod`.
- [x] BAIL / délégations — BAIL `reference:read` seul ; délégations désactivées → 501 ; testés.
- [x] Scan secrets (basique, git grep) — aucun secret réel trouvé ; `.env.example` placeholder vérifié.
- [x] Revue config sécurité (lecture) — CSRF désactivé B-05 (stateless Bearer) ; CORS restrictif ; actuator `health,info` + `show-details=never` ; H2 absent ; `ddl-auto=validate` ; Flyway clean-disabled.
- [x] OWASP ASVS / API Security Top 10 — checklist ciblée formalisée (`docs/recette/E8_ASVS_API_TOP10_CHECKLIST.md`).
- [ ] Scan dépendances vulnérables (OWASP dependency-check / CI) — À EXÉCUTER.
- [ ] Sauvegarde/restauration PostgreSQL — runbook rédigé (`E8_BACKUP_RESTORE_RUNBOOK.md`) ; **preuve d’exécution À EXÉCUTER**.
- [ ] Performance smoke — À EXÉCUTER.
- [x] Matrice de permissions validée métier/sécurité — `E8_MATRICE_PERMISSIONS.md` (V52).
- [x] Arbitrage points À VALIDER SUIVI §9 + ADR-0026 — 8 arbitrages résolus le 2026-12-05.
- [x] Délégations (`/api/v1/delegations`) — désactivées par flag, 501 `NOT_IMPLEMENTED`, reportées P1.

## 4. Écarts / observations

- **Aucun écart bloquant** constaté sur les contrôles locaux exécutés (301 tests verts).
- Référentiels géographiques exposés en lecture seule (`reference:read`) — couvre le gap "référentiels read API" du Module 0 chap. 1 (catalogue). Écritures (`reference:manage`) réservées à ADMIN.
- Un correctif latent M2 a été nécessaire : `deleteResult` supprime désormais explicitement les hypothèses avant le résultat (alignement sur `ON DELETE CASCADE`), sinon le nouveau contrôle de session déclenchait le flush et révélait une référence à une entité supprimée.
- **8 arbitrages du 2026-12-05 appliqués (V52)** : ADMIN strictement technique (`project:read_metadata` seul) ; écritures ADMIN retirées ; masquage M8-V01 backend ; audit ADMIN global / DIR par organisation ; `must_change_password` bloquant ; secrets sans défaut + TOTP chiffré + codes de secours usage unique ; BAIL sans projet ; délégations P1 (501). Détail : ADR-0026 §5–§9 et `E8_MATRICE_PERMISSIONS.md` §3.
- SHA-256 pour le refresh token (ADR-0004) et 429 non persistés restent des choix documentés à confirmer en recette.
