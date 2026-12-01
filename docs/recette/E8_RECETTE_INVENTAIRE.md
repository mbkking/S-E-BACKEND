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

## 3. Contrôles recette restants (à exécuter)

- [ ] OWASP ASVS / API Security Top 10 — revue ciblée socle (SOURCE cadrage §8).
- [ ] CORS/CSRF/headers — vérification cohérence config.
- [ ] Scan secrets / dépendances vulnérables.
- [ ] Sauvegarde/restauration PostgreSQL (procédure + preuve).
- [ ] Performance smoke.
- [ ] Matrice de permissions validée métier/sécurité.
- [ ] Arbitrage points À VALIDER SUIVI §9 (HIBP, SMTP recette, 429 archivage, deviceInfo.label, SHA-256 refresh, TTL access post-révocation, rétention audit, périmètre lecture audit).

## 4. Écarts constatés

_Aucun écart bloquant constaté à ce stade par l’inventaire heuristique. Les contrôles de §3 restent à exécuter._