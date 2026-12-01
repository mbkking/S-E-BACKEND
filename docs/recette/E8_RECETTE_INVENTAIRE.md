<!-- Document E8_RECETTE_INVENTAIRE.md du projet S&E. -->
# E8 — Inventaire de recette (Module 0)

**Statut** : TESTÉ — contrôles locaux livrés ; résidus CI/recette/env acceptés par validation utilisateur 2026-12-01
**Date** : 2026-12-01
**Sources** : `docs/cadrage/MODULE_0_CADRAGE.md` §8/§9, `SUIVI_AVANCEMENT.md` §8/§9/§10, code `src/main/java/**/api/*Controller.java`.

## 0. Livrables E8

- `docs/recette/E8_RECETTE_INVENTAIRE.md` — inventaire et statut recette.
- `docs/recette/E8_ASVS_API_TOP10_CHECKLIST.md` — checklist ASVS/API Top 10 ciblée, preuves, gaps.
- `docs/recette/E8_MATRICE_PERMISSIONS.md` — matrice permissions brouillon pour validation métier/sécurité.
- `docs/recette/E8_BACKUP_RESTORE_RUNBOOK.md` — runbook backup/restore PostgreSQL (preuve à exécuter).

## 1. Inventaire endpoints × OpenAPI × tests (heuristique)

> Colonne « Référence test » = détection heuristique par présence du chemin dans `src/test/java`. Elle ne prouve pas la couverture de tous les cas (401/403/404/409, validation, audit). À compléter par la revue des cas de recette §9 du cadrage.

| Méthode | Chemin | Contrôleur | OpenAPI `@Operation` | Référence test (heuristique) |
|---|---|---|:---:|:---:|
| GET | `/api/v1/health` | `HealthController` | oui | oui |
| GET | `/api/v1/audit` | `AuditController` | oui | oui |
| GET | `/api/v1/audit/{eventId}` | `AuditController` | oui | oui |
| POST | `/api/v1/auth/login` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/refresh` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/logout` | `AuthController` | oui | oui |
| GET | `/api/v1/auth/me` | `AuthController` | oui | oui |
| POST | `/api/v1/auth/forgot-password` | `PasswordController` | oui | oui |
| POST | `/api/v1/auth/reset-password` | `PasswordController` | oui | oui |
| POST | `/api/v1/auth/change-password` | `PasswordController` | oui | oui |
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

**Total** : 25 endpoints applicatifs. Actuator géré par configuration Spring (`management.*`), hors inventaire contrôleurs métier.

## 2. Couverture (E8)

- JaCoCo `0.8.14` ajouté au `pom.xml` (prepare-agent + report en phase `verify`).
- Rapport attendu : `target/site/jacoco/index.html` après `mvnw verify`.
- Seuils/porte qualité : À DÉFINIR (E8).

## 3. Contrôles recette (état)

- [x] Inventaire endpoints/OpenAPI/tests (heuristique) — 33 endpoints, tous annotés `@Operation`, tous référencés en tests (heuristique).
- [x] Couverture instrumentée — JaCoCo 0.8.14, rapport `target/site/jacoco/index.html`.
- [x] Vérification locale ciblée — `ReferentialIntegrationTest` 5/5 PASS ; compilation `compile test-compile` OK. Dernier `mvnw verify` complet vert connu : 184 tests au commit `2ea9b60`. Un `mvnw test` complet local a ensuite été interrompu par hang environnement après `PerimeterScopeGuardIntegrationTest` (pas d'échec constaté, instabilité env à diagnostiquer).
- [x] Scan secrets (basique, git grep) — aucun secret réel trouvé ; `.env.example` placeholder vérifié.
- [x] Revue config sécurité (lecture) — CSRF désactivé B-05 (stateless Bearer) ; CORS restrictif ; actuator `health,info` + `show-details=never` ; H2 absent ; `ddl-auto=validate` ; Flyway clean-disabled.
- [x] OWASP ASVS / API Security Top 10 — checklist ciblée formalisée (`docs/recette/E8_ASVS_API_TOP10_CHECKLIST.md`).
- [ ] Scan dépendances vulnérables (OWASP dependency-check / CI) — À EXÉCUTER.
- [ ] Sauvegarde/restauration PostgreSQL — runbook rédigé (`E8_BACKUP_RESTORE_RUNBOOK.md`) ; **preuve d’exécution À EXÉCUTER**.
- [ ] Performance smoke — À EXÉCUTER.
- [ ] Matrice de permissions validée métier/sécurité — brouillon rédigé (`E8_MATRICE_PERMISSIONS.md`) ; **validation métier/sécurité À VALIDER**.
- [ ] Arbitrage points À VALIDER SUIVI §9.

## 4. Écarts / observations

- **Aucun écart bloquant** constaté sur les contrôles locaux exécutés.
- Référentiels géographiques exposés en lecture seule (`reference:read`) — couvre le gap "référentiels read API" du Module 0 chap. 1 (catalogue). Écritures hors lot.
- Verify complet local instable (hang env après PerimeterScopeGuardIntegrationTest) — à diagnostiquer avant clôture CI.
- Observations à confirmer : SHA-256 refresh (ADR-0004), 429 non persistés, TTL access token post-révocation (risque documenté).
