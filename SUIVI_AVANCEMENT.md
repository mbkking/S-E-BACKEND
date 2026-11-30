# Suivi d'avancement — Plateforme Suivi-Évaluation (backend)

**Projet :** plateforme de suivi-évaluation ONG — backend `S-E-backend`
**Lot courant :** E3 — Authentification (login, JWT, refresh rotatif, rate limit, verrouillage, audit)
**Dernière mise à jour :** 2026-11-30
**Statut global :** E0, E1 et E2 terminés et validés ; **E3 en cours**.
**Documents de référence :** `Catalogue_API.pdf` v1.1 (67 p.), `Cahier_des_charge.pdf` (62 p.), `docs/cadrage/MODULE_0_CADRAGE.md`.

> Règle de tenue de ce fichier : il est mis à jour **à chaque lot ou changement**, dans le même commit que le code concerné. Un lot n'est marqué `TERMINÉ` que si le code compile, les tests passent et la documentation/OpenAPI est à jour. Un lot sans test n'est jamais marqué terminé.

---

## 1. Légende des statuts

| Statut | Signification |
|---|---|
| `À FAIRE` | Identifié, non commencé. |
| `EN COURS` | Travail engagé, non vérifié. |
| `LIVRÉ` | Produit fourni, en attente de revue/validation. |
| `TESTÉ` | Compile et tests automatisés verts. |
| `TERMINÉ` | Compile, testé, documenté, revu et validé. |
| `BLOQUÉ` | Dépend d'une décision ou d'un élément externe. |
| `HORS LOT` | Identifié, explicitement hors du périmètre courant. |

---

## 2. État global par lot

| Lot | Objet | Statut | Preuve / remarque |
|---|---|---|---|
| E0 | Cadrage, synthèse croisée, matrice de traçabilité, architecture, modèle de données, plan Flyway, plan d'incréments | `TERMINÉ` | Validé le 2026-11-30. `docs/cadrage/MODULE_0_CADRAGE.md`, `docs/adr/*.md`, ce fichier. |
| E1 | Socle technique : POM, profils, Flyway, enveloppe/erreurs, `requestId`, OpenAPI, sécurité de base, health, Testcontainers | `TERMINÉ` | Validé le 2026-11-30 ; commit `e34a266`. `mvn verify` vert (24 tests) + démarrage réel vérifié. |
| E2 | Modèle identité : migrations V2–V14, entités, repositories, seeds, bootstrap admin | `TERMINÉ` | Validé le 2026-11-30 ; commit `836e192`. `mvn verify` vert (43 tests) ; V1–V14 appliquées ; `ddl-auto=validate` ; contraintes, seeds et bootstrap testés. |
| E3 | Login / JWT / refresh rotatif / rate limit / verrouillage / audit auth | `EN COURS` | Démarré après validation E2. |
| E4 | Cycle de vie session et mot de passe (`logout`, reset, change, `me`) | `À FAIRE` | Dépend de E3. |
| E5 | RBAC + périmètres, refus par défaut, anti-IDOR | `À FAIRE` | Dépend de E2/E3. |
| E6 | Administration utilisateurs / rôles / permissions / affectations | `À FAIRE` | Dépend de E5. |
| E7 | Audit : consultation, filtres, immuabilité, minimisation | `À FAIRE` | Dépend de E2/E6. |
| E8 | Durcissement et recette du socle | `À FAIRE` | Dépend de E3–E7. |
| E9 (P1) | Compléments : invitations, appareils, MFA, délégations, sessions avancées | `HORS LOT` du socle | Dépend de E8 et de B-11. |
| M1–M10 | Modules métier | `HORS LOT` | Interdit avant validation du socle. |

---

## 3. Travaux réalisés

### 3.1 Livrables

| Livrable | Emplacement | Statut |
|---|---|---|
| Synthèse croisée chapitres 0 et 1 | `docs/cadrage/MODULE_0_CADRAGE.md` §1 | `TERMINÉ` |
| Matrice de traçabilité (C, A, U, D, X) | `docs/cadrage/MODULE_0_CADRAGE.md` §2 | `TERMINÉ` |
| Matrice de permissions indicative | `docs/cadrage/MODULE_0_CADRAGE.md` §3 | `LIVRÉ` — non signée métier |
| Ambiguïtés et décisions B-01 à B-14 | `docs/cadrage/MODULE_0_CADRAGE.md` §4 | `TERMINÉ` — validées le 2026-11-30 |
| Architecture modulaire et arborescence cible | `docs/cadrage/MODULE_0_CADRAGE.md` §5 | `TERMINÉ` |
| Modèle de données initial | `docs/cadrage/MODULE_0_CADRAGE.md` §6 | `TERMINÉ` |
| Plan des migrations Flyway V1–V14 | `docs/cadrage/MODULE_0_CADRAGE.md` §7 | `TERMINÉ` |
| Plan des incréments E0–E9 | `docs/cadrage/MODULE_0_CADRAGE.md` §8 | `TERMINÉ` |
| Stratégie de tests | `docs/cadrage/MODULE_0_CADRAGE.md` §9 | `TERMINÉ` |
| ADR courts (choix structurants) | `docs/adr/ADR-0001` à `ADR-0008` | `TERMINÉ` — statut « Accepté » |
| Suivi d'avancement | `SUIVI_AVANCEMENT.md` | `TERMINÉ` |
| POM nettoyé (PostgreSQL, Testcontainers, Argon2, mail ; GraphQL/Lombok retirés) | `pom.xml` | `TESTÉ` |
| Configuration par profils + `.env.example` | `src/main/resources/application*.yml`, `.env.example` | `TESTÉ` |
| Migration V1 et validation du schéma | `src/main/resources/db/migration/V1__create_organizations.sql` | `TESTÉ` |
| Enveloppe, pagination/tri, erreurs RFC 9457 | `com/ong/se/common/api`, `common/error`, `common/web` | `TESTÉ` |
| Sécurité de base, CORS, OpenAPI, health | `com/ong/se/common/security`, `common/config`, `com/ong/se/health` | `TESTÉ` |
| Tests unitaires et d'intégration Testcontainers | `src/test/java` | `TESTÉ` — 43 tests verts (E1+E2) |
| Migrations V2–V14 (géographie, projets, identité, RBAC, sessions, audit, seeds, index) | `src/main/resources/db/migration` | `TESTÉ` — 14 migrations appliquées |
| Entités JPA et repositories par feature | `com/ong/se/{organization,reference,project,identity,audit}` | `TESTÉ` — mapping validé par Hibernate |
| Seeds permissions/rôles système | `V12__seed_permissions.sql`, `V13__seed_system_roles.sql` | `TESTÉ` — 23 permissions, 9 rôles, 70 liens |
| Bootstrap admin idempotent (Argon2id, mot de passe temporaire, audit) | `com/ong/se/identity/infrastructure/bootstrap` | `TESTÉ` — création, idempotence, refus mot de passe court |
| Tests E2 (migrations, contraintes, seeds, mapping, bootstrap) | `src/test/java/com/ong/se/persistence`, `identity` | `TESTÉ` — 19 tests E2 |

### 3.2 Constats sur l'environnement et le dépôt existant

| Élément | Constat | Conséquence |
|---|---|---|
| Java | OpenJDK/Microsoft JDK 21.0.12 présent ; `JAVA_HOME` requis pour le wrapper. | Conforme à l'exigence Java 21. |
| Maven | Wrapper Maven 3.10.2. | Conforme. |
| Compilation | `mvnw compile` réussit. | Base saine. |
| Tests | `mvnw verify` vert : **43 tests** (24 E1 + 19 E2), dont intégration Testcontainers PostgreSQL 18.4 avec conteneur singleton. | E1/E2 vérifiés. |
| PostgreSQL | PostgreSQL 18.4 installé, service `postgresql-x64-18` démarré ; version 18.4 utilisée aussi dans Testcontainers. | Version cible : PostgreSQL 18.4. |
| Docker | Démon Docker 29.7.2 vérifié ; image `postgres:18.4-alpine` utilisée par les tests. | Testcontainers opérationnel. |
| Git | Dépôt initialisé sur `main` le 2026-11-30 ; commits E0, E1 et E2. | Règle « même commit » applicable. |
| POM | Spring Boot 4.2.0, starters modulaires, Springdoc 3.2.1 ; driver PostgreSQL, Flyway PostgreSQL, Testcontainers 2.0.5, BouncyCastle 1.80, mail, configuration-processor ; GraphQL codegen et Lombok retirés. | E1 propre. |
| Package | `com.ong.se` ; application `SeBackendApplication`. | B-14 appliquée. |
| Configuration | `application.yml`, `application-local.yml`, `application-test.yml` ; `.env.example` sans secret. | E1 livré. |
| Migrations | V1–V14 appliquées sur base vide, validées par `ddl-auto=validate`. | E2 vérifié. |
| Bootstrap | Désactivé par défaut ; activable par `BOOTSTRAP_*`, idempotent, Argon2id, audit sans secret. | E2 vérifié. |

### 3.3 E1 — Socle technique livré

| Élément | Contenu |
|---|---|
| POM | Spring Boot 4.2.0, Java 21 ; PostgreSQL, Flyway + module PostgreSQL, Testcontainers 2.0.5 (`testcontainers-postgresql`, `testcontainers-junit-jupiter`), `spring-boot-testcontainers`, BouncyCastle 1.80, Spring Mail ; plugin GraphQL et Lombok supprimés. |
| Configuration | `application.yml` (commune), `application-local.yml`, `application-test.yml` ; variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_POOL_SIZE`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS` ; `.env.example` fourni. |
| Flyway | `V1__create_organizations.sql` ; `ddl-auto=validate`, `clean-disabled=true`, nommage validé, aucune donnée réelle. |
| API commune | `ApiResponse`/`PageResponse`/`PageMeta`, `PageRequestFactory` (page 0, taille 20, plafond 100), `SortWhitelist` (liste blanche, 400 sinon), `ApiResponseFactory` avec horloge UTC. |
| Erreurs | `ErrorCode`, `ApiException` et sous-types, `FieldErrorItem`, `ProblemDetailsFactory`, `ProblemDetailsWriter`, `GlobalExceptionHandler` (RFC 9457, `code`, `requestId`, `timestamp`, `fieldErrors`). |
| Traçabilité | `RequestContextFilter` (`X-Request-Id`, `X-Correlation-Id` sûr, MDC, nettoyage en fin de requête), horodatage ISO-8601 UTC. |
| Sécurité | Chaîne sans état, refus par défaut, `formLogin`/`httpBasic`/`logout` désactivés, CSRF désactivé conformément à B-05, CORS restrictif par configuration, entry point 401 et access denied 403 en `application/problem+json`, actuator hors santé refusé. |
| OpenAPI | `OpenAPI` avec titre, version, serveur et schéma `bearerAuth` ; `/v3/api-docs` et Swagger UI publics. |
| Santé | `GET /api/v1/health` public, enveloppe `data`/`meta`, sans donnée sensible ; actuator `health` exposé. |
| Tests | 24 tests verts : `PageRequestFactoryTest` (5), `ProblemDetailsFactoryTest` (2), `RequestContextFilterTest` (4), `SortWhitelistTest` (6), `HealthControllerIntegrationTest` (4), `SeBackendApplicationTests` (3). |

**Preuves d'exécution (2026-11-30) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, 24 tests, 0 échec, 0 erreur. |
| `POST`/`GET` health réel (jar + PostgreSQL conteneurisé) | `200` avec `data.status=UP`, `meta.requestId`, `meta.timestamp`. |
| `GET /api/v1/users` sans jeton | `401`, `application/problem+json`, `code=UNAUTHENTICATED`, `requestId` présent. |
| `GET /v3/api-docs` | `200`, schéma OpenAPI généré. |
| Flyway sur base vide | V1 `create organizations`, `success=t`. |

**Points volontairement reportés :**

- JWT, refresh token, rate limiting et verrouillage : E3–E4 (le socle E1 refuse déjà tout accès non authentifié).
- Entités, migrations V2–V14, seeds et bootstrap admin : E2.
- Audit applicatif et consultation : E7.
- Adaptations Spring Boot 4 / Spring Security 7 / Jackson 3 : validées par compilation et tests ; le bean filtre est nommé `apiRequestContextFilter` pour éviter la collision avec le bean `requestContextFilter` de Spring Boot.

### 3.4 E2 — Modèle identité, RBAC et données de référence

| Élément | Contenu |
|---|---|
| Migrations | `V2` géographie normalisée ; `V3` ancre `projects` ; `V4` `users` ; `V5` `roles`/`permissions`/`role_permissions` ; `V6` `user_role_assignments` ; `V7` `auth_sessions`/`refresh_tokens` ; `V8` `password_reset_tokens` ; `V9` `login_attempts` ; `V10` `audit_events` ; `V11` triggers append-only ; `V12` seeds permissions ; `V13` seeds rôles ; `V14` index et contraintes. |
| Entités / repositories | `organization`, `reference` (région→département→commune→village), `project.ProjectRef`, `identity` (User, Role, Permission, UserRoleAssignment, AuthSession, RefreshToken, PasswordResetToken, LoginAttempt), `audit.AuditEvent` ; repositories Spring Data par feature. |
| Contraintes clés | email unique et minuscule ; unicité d'affectation `NULLS NOT DISTINCT` ; au plus un niveau géographique par affectation ; `token_hash` unique et hexadécimal ; `expires_at > created_at` ; audit immuable (UPDATE/DELETE/TRUNCATE refusés). |
| Seeds | 23 permissions du socle ; 9 rôles `ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL` ; 70 liens rôle-permission. Les droits ambigus du cadrage (`DIR`/`audit:read`, `BAIL`/`project:read_metadata`) restent **non accordés par défaut**. |
| Bootstrap admin | Activation par `BOOTSTRAP_ENABLED` + variables `BOOTSTRAP_*` ; idempotent ; Argon2id ; mot de passe temporaire (`must_change_password=true`) ; audit `BOOTSTRAP_ADMIN_CREATED` sans email, mot de passe ni hash. |
| Configuration | `app.bootstrap.*` dans `application.yml`, désactivé en `test` ; `.env.example` documente les variables sans secret réel. |
| Aucun endpoint métier | E2 reste un lot de modèle et de données ; les endpoints d'authentification arrivent en E3/E4, le RBAC effectif en E5. |

**Preuves d'exécution (2026-11-30) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **43 tests**, 0 échec, 0 erreur. |
| Migrations base vide | V1→V14 appliquées, version courante `14`, 14 entrées d'historique. |
| Validation du schéma | `ddl-auto=validate` passe au démarrage de tous les contextes de test. |
| Contraintes | Doublon email, email non minuscule, doublon d'affectation avec `NULL`, zone multiple, doublon de `token_hash`, UPDATE/DELETE d'audit : tous refusés. |
| Seeds | 23 permissions, 9 rôles, 70 liens ; matrice vérifiée côté SQL et côté `@ManyToMany`. |
| Bootstrap | Compte créé avec hash Argon2id, `must_change_password=true`, rôle `ADMIN`, audit sans secret ; second appel idempotent ; mot de passe court refusé sans fuite dans le message. |

**Points volontairement reportés :**

- Authentification (login, JWT RS256, refresh rotatif, rate limiting, verrouillage) : E3.
- Résolution effective des permissions et des périmètres, anti-IDOR : E5.
- CRUD d'administration et invariants (dernier administrateur) : E6.
- Consultation et filtres d'audit : E7.
- Validation métier de la matrice de permissions et des droits ambigus : avant signature de la recette (E8).

---

## 4. Décisions bloquantes — état

Toutes les décisions ci-dessous ont été **validées le 2026-11-30** et sont intégrées au cadrage et aux ADR. B-01 à B-04, B-07 et B-13 sont appliquées en E2 ; B-05, B-06 et B-14 le sont déjà dans le socle E1.

| ID | Sujet | Décision retenue | Statut |
|---|---|---|---|
| B-01 | Modèle d'organisation | Table `organizations` minimale, mono-tenant par défaut | Validé le 2026-11-30 |
| B-02 | Représentation des zones | Référentiels normalisés `regions → departments → communes → villages`, une seule zone par affectation | Validé le 2026-11-30 |
| B-03 | Ancrage projet | Table `projects` minimale comme ancre de périmètre, sans API métier | Validé le 2026-11-30 |
| B-04 | Création de compte | Mot de passe temporaire + changement obligatoire (MVP), invitations en P1 | Validé le 2026-11-30 |
| B-05 | Transport du refresh token | Body JSON, API-first, pas de cookie, CSRF désactivé et justifié | Validé le 2026-11-30 — appliqué en E1 (CSRF off) |
| B-06 | Algorithme JWT | RS256, clés hors dépôt, `kid`, rotation documentée | Validé le 2026-11-30 |
| B-07 | Permissions administrables | Catalogue en lecture seule seedé, rôles système protégés | Validé le 2026-11-30 |
| B-08 | Statut via `PATCH /users` | Statut modifiable uniquement par commandes dédiées | Validé le 2026-11-30 |
| B-09 | Accès ADMIN aux métadonnées projet | Permission bornée `project:read_metadata`, sans accès métier | Validé le 2026-11-30 |
| B-10 | Dernier administrateur | Invariant : impossible de retirer le dernier porteur du droit d'administration des rôles | Validé le 2026-11-30 |
| B-11 | MFA | Reporté en P1 après E8 | Validé le 2026-11-30 — hors lot socle |
| B-12 | Politique 403/404 | 403 droit manquant sur ressource connue ; 404 hors périmètre/inconnue | Validé le 2026-11-30 |
| B-13 | Codes de rôles | `ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL` | Validé le 2026-11-30 |
| B-14 | Package / nommage | `com.ong.se` | Validé le 2026-11-30 — appliqué en E1 |

**Décisions validées : E1 et E2 sont acceptés ; E3 peut démarrer.**

---

## 5. Périmètre fonctionnel visé par le Module 0

### 5.1 Inclus

- Conventions communes : enveloppe `data`/`meta`, pagination 0-based avec taille plafonnée, tri sur liste blanche, erreurs RFC 9457 avec code applicatif et `fieldErrors`, `requestId`/`correlationId`, horodatage UTC.
- Authentification : login, refresh rotatif, logout, forgot/reset/change password, `me`.
- Sécurité : JWT court, refresh opaque haché, rate limiting, verrouillage temporaire, CORS restrictif, aucun secret dans les logs.
- RBAC : multi-rôles, affectations contextualisées organisation/projet/zone, refus par défaut, ADMIN sans accès nominatif.
- Administration : utilisateurs, rôles, permissions, affectations, activation/désactivation/déverrouillage.
- Audit append-only : connexions, échecs, changements de rôles/permissions/comptes, consultation.
- Référentiels géographiques en lecture (dépendance de périmètre).
- Santé : `GET /api/v1/health` public minimal + actuator restreint.

### 5.2 Explicitement hors lot

- Modules métier M1–M10 (projets détaillés, bénéficiaires, indicateurs, collecte, rapports…).
- Import/administration des référentiels géographiques.
- Bailleurs/partenaires, notifications, paramètres applicatifs, privacy/HAPDP.
- Invitations, appareils, MFA, délégations (E9/P1).
- Idempotence offline (`Idempotency-Key`), prévue plus tard.

---

## 6. Contrats API prévus (socle)

| Groupe | Endpoints | Lot |
|---|---|---|
| Auth | `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `POST /auth/forgot-password`, `POST /auth/reset-password`, `POST /auth/change-password`, `GET /auth/me` | E3/E4 |
| Utilisateurs | `GET/POST /users`, `GET/PATCH /users/{userId}`, `POST /users/{id}/activate`, `POST /users/{id}/deactivate`, `POST /users/{id}/unlock` | E6 |
| Affectations | `POST /users/{id}/roles`, `DELETE /users/{id}/roles/{assignmentId}` | E6 |
| Rôles | `GET/POST /roles`, `GET/PATCH /roles/{roleId}`, `PUT /roles/{roleId}/permissions` | E6 |
| Permissions | `GET /permissions` | E6 |
| Audit | `GET /audit`, `GET /audit/{eventId}` | E7 |
| Référentiels | `GET` régions / départements / communes / villages | E5 (lecture ; modèle en E2) |
| Santé | `GET /api/v1/health` | E1 |
| P1 (hors socle) | sessions, appareils, invitations, MFA, délégations | E9 |

Conventions : préfixe `/api/v1`, enveloppe `data`/`meta`, pagination dès la page 0, tri sur liste blanche, erreurs RFC 9457, verrouillage optimiste (`version` / `If-Match` → 409).

---

## 7. Migrations Flyway prévues

| Version | Fichier | Objet |
|---|---|---|
| V1 | `V1__create_organizations.sql` | Organisations |
| V2 | `V2__create_reference_geography.sql` | Régions, départements, communes, villages |
| V3 | `V3__create_projects_scope_anchor.sql` | Table `projects` minimale (ancre) |
| V4 | `V4__create_users.sql` | Utilisateurs |
| V5 | `V5__create_roles_permissions.sql` | Rôles, permissions, liaison |
| V6 | `V6__create_user_role_assignments.sql` | Affectations contextualisées |
| V7 | `V7__create_auth_sessions_refresh_tokens.sql` | Sessions et refresh tokens |
| V8 | `V8__create_password_reset_tokens.sql` | Jetons de reset |
| V9 | `V9__create_login_attempts.sql` | Tentatives de connexion |
| V10 | `V10__create_audit_events.sql` | Journal d'audit |
| V11 | `V11__create_audit_immutability.sql` | Trigger append-only |
| V12 | `V12__seed_permissions.sql` | Catalogue des permissions |
| V13 | `V13__seed_system_roles.sql` | Rôles système + matrice |
| V14 | `V14__create_indexes_and_constraints.sql` | Index et contraintes complémentaires |

Règles : `ddl-auto=validate` (jamais `update`/`create`), aucune migration appliquée réécrite, sauvegarde `pg_dump` avant migration, rollback = restauration ou migration corrective forward-only. Aucun secret ni compte réel dans les migrations ; bootstrap admin par commande documentée.

**État E2 :** toutes les migrations **V1–V14 sont appliquées et testées** sur base vide PostgreSQL 18.4. Les seeds V12/V13 sont versionnés et ne doivent plus être modifiés ; toute évolution passe par V15+.

---

## 8. Tests et qualité — état

| Élément | État |
|---|---|
| Compilation | `mvnw verify` OK : `BUILD SUCCESS`, **43 tests**, 0 échec, 0 erreur. |
| Tests E1 | 24 tests : `PageRequestFactoryTest` (5), `ProblemDetailsFactoryTest` (2), `RequestContextFilterTest` (4), `SortWhitelistTest` (6), `HealthControllerIntegrationTest` (4), `SeBackendApplicationTests` (3). |
| Tests E2 | 19 tests : `FlywayMigrationIntegrationTest` (3), `ReferenceDataSeedIntegrationTest` (5), `SchemaConstraintIntegrationTest` (6), `IdentityModelIntegrationTest` (2), `BootstrapAdminIntegrationTest` (3). |
| Intégration | Un unique conteneur PostgreSQL `postgres:18.4-alpine` démarré pour la JVM de test (`PostgresIntegrationTest`, propriétés dynamiques) ; `ddl-auto=validate` vérifie le schéma Flyway à chaque contexte. |
| Couverture cible | Priorité aux règles de sécurité (auth, RBAC, périmètres, audit) à partir de E3/E5 ; mesure à instrumenter en E8. |
| Outils en place | JUnit 5, Mockito, Spring Boot Test, MockMvc, Testcontainers PostgreSQL. |
| Definition of Done | Compile + tests verts + OpenAPI + audit + mise à jour de ce fichier, dans le même commit. |

**Vérifications manuelles E1 (2026-11-30) :** health 200 avec enveloppe ; `GET /api/v1/users` sans jeton → 401 `application/problem+json` (`UNAUTHENTICATED`) ; `/v3/api-docs` → 200 ; Flyway V1 `success=t` sur base vide.

**Vérifications E2 (2026-11-30) :** 14 migrations appliquées en base vide ; schéma validé par Hibernate ; contraintes d'unicité, de zone, de token et d'immuabilité d'audit refusées correctement ; 23 permissions / 9 rôles / 70 liens ; bootstrap idempotent et audit sans secret.

---

## 9. Risques et points ouverts

| Risque / point | Impact | Action |
|---|---|---|
| Décisions B-01 à B-14 | **Levé** : validées le 2026-11-30 et appliquées pour B-01/B-02/B-03/B-04/B-07/B-13 en E2. | B-06/B-10/B-12 restent à appliquer en E3/E5. |
| Dépôt Git | **Levé** : E0, E1 et E2 commités et validés. | Maintenir la règle « même commit » code + suivi. |
| Matrice de permissions non signée | Les seeds V12/V13 sont en place mais les droits ambigus restent non accordés par défaut (`DIR`/`audit:read`, `BAIL`/`project:read_metadata`). | Validation métier/sécurité avant E8 ; toute évolution par migration V15+. |
| Bootstrap admin | Compte initial sans mot de passe par défaut : dépend de `BOOTSTRAP_*`. | Fournir les variables via secrets d'environnement, exécuter une fois, changer le mot de passe. |
| Compatibilité Spring Boot 4.2.0 / Springdoc 3.2.1 / Jackson 3 / Security 7 | **Levé en E1/E2** : démarrage réel, mapping JPA et tests verts. | Surveiller les montées de version mineures. |
| Docker/Testcontainers | **Levé** : Docker 29.7.2, conteneur singleton `postgres:18.4-alpine`. | Garder l'image figée en CI. |
| Absence de fournisseur SMTP | Reset/invitation non testables en réel | Fournir un SMTP de dev en E4 ; ne jamais logger les jetons. |
| Version PostgreSQL cible | **Figée** : 18.4 (local et Testcontainers). | Aligner la CI. |
| MFA reporté | Écart possible avec la recette | Décision B-11 explicite, risque accepté (P1). |
| Mot de passe local `postgres` inconnu | Tests manuels hors conteneur impossibles | Utiliser Testcontainers ou un conteneur dédié à credentials explicites. |
| Aucun endpoint d'authentification en E2 | Le socle reste inutilisable fonctionnellement | E3/E4 avant toute démonstration de bout en bout. |

---

## 10. Prochaines actions

1. **E2 accepté le 2026-11-30.** E3 démarré.
2. **E3 :** `POST /auth/login`, JWT RS256 (B-06), refresh opaque rotatif, rate limiting, verrouillage, audit d'authentification.
3. **E4 :** logout, forgot/reset/change password, `me`, révocation de sessions.
4. **E5/E6 :** RBAC contextualisé (B-01/B-02/B-03/B-09/B-12), invariant dernier administrateur (B-10), administration.
5. **E7/E8 :** audit consultable, durcissement et recette ; validation métier de la matrice de permissions.
6. **Ne pas démarrer** M1–M10 avant validation du socle (E8).

---

## 11. Journal des modifications

| Date | Lot | Changement | Auteur |
|---|---|---|---|
| 2026-11-30 | E0 | Lecture complète des deux PDF, analyse croisée, création du document de cadrage, des ADR et de ce suivi. Aucun code métier. | Agent |
| 2026-11-30 | E0 | Validation des décisions B-01 à B-14 ; ADR passés en « Accepté » ; `git init` sur `main` et commit `docs(e0)`. | Agent / Utilisateur |
| 2026-11-30 | E1 | Socle technique : POM nettoyé (Boot 4.2.0, Java 21, PostgreSQL, Flyway, Testcontainers, Argon2), profils `application*.yml` + `.env.example`, Flyway V1 `organizations`, enveloppe `data`/`meta`, pagination 0-based plafonnée, tri sur liste blanche, erreurs RFC 9457 (`code`, `requestId`, `timestamp`, `fieldErrors`), filtre `X-Request-Id`/`X-Correlation-Id`, sécurité sans état refus par défaut + CSRF off (B-05) + CORS restrictif, OpenAPI/Swagger, `GET /api/v1/health`, 24 tests dont intégration Testcontainers PostgreSQL 18.4. `mvn verify` vert ; smoke test réel (health 200, 401 RFC 9457, OpenAPI 200, V1 `success=t`). | Agent |
| 2026-11-30 | E2 | Modèle identité : migrations V2–V14 (géographie, projets, users, RBAC, sessions/jetons, reset, tentatives, audit append-only, seeds, index/contraintes) ; entités JPA et repositories par feature ; 23 permissions, 9 rôles système et 70 liens ; bootstrap admin idempotent Argon2id avec mot de passe temporaire et audit sans secret ; conteneur Testcontainers singleton ; 43 tests verts dont migrations base vide, `ddl-auto=validate`, contraintes SQL (email, affectation `NULLS NOT DISTINCT`, zone unique, token unique, audit immuable), seeds, mapping JPA et bootstrap. Aucun endpoint métier. Commit `836e192`. | Agent |
| 2026-11-30 | E2 | **Validation utilisateur de E2.** E3 autorisé. | Utilisateur |
