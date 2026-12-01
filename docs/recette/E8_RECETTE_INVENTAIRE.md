# E8 — Inventaire de recette (Module 0)

**Statut** : EN_COURS (E8 démarré)  
**Date** : 2026-12-01  
**Sources** : `docs/cadrage/MODULE_0_CADRAGE.md` §8/§9, `SUIVI_AVANCEMENT.md` §8/§9/§10, code `src/main/java/**/api/*Controller.java`.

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

- [x] Inventaire endpoints/OpenAPI/tests (heuristique) — 25 endpoints, tous annotés `@Operation`, tous référencés en tests (heuristique).
- [x] Couverture instrumentée — JaCoCo 0.8.14, rapport `target/site/jacoco/index.html`, `mvnw verify` vert (184 tests).
- [x] Scan secrets (basique, git grep) — aucun secret réel trouvé ; résultats : doc JWT_KEYS.md (exemple format), test JwtKeyLoaderTest (clé invalide volontaire pour test négatif). Aucun `.env`/`.pem`/`.key` commité.
- [x] Revue config sécurité (lecture) — CSRF désactivé par design B-05 (API stateless Bearer) ; CORS restrictif (`allow-credentials=false`, origines/env) ; actuator exposé `health,info` uniquement, `show-details=never` ; erreurs sans stacktrace/message ; H2 absent ; `ddl-auto=validate` ; Flyway clean-disabled.
- [ ] OWASP ASVS / API Security Top 10 — revue ciblée approfondie (reste à formaliser).
- [ ] Scan dépendances vulnérables (NVD/OWASP dependency-check ou équivalent CI) — à exécuter (téléchargement DB requis).
- [ ] Sauvegarde/restauration PostgreSQL (procédure + preuve).
- [ ] Performance smoke.
- [ ] Matrice de permissions validée métier/sécurité.
- [ ] Arbitrage points À VALIDER SUIVI §9 (HIBP, SMTP recette, 429 archivage, deviceInfo.label, SHA-256 refresh, TTL access post-révocation, rétention audit, périmètre lecture audit).

## 4. Écarts / observations

- **Aucun écart bloquant** constaté lors des contrôles automatisés/basiques.
- Observations à confirmer en revue sécurité : empreinte SHA-256 refresh (ADR-0004, À VALIDER) ; 429 non persistés ; TTL access token post-révocation (risque documenté).