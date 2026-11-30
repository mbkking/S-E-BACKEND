# Suivi d'avancement — Plateforme Suivi-Évaluation (backend)

**Projet :** plateforme de suivi-évaluation ONG — backend `S-E-backend`
**Lot courant :** E1 — Socle technique (livré et testé, en attente de revue)
**Dernière mise à jour :** 2026-11-30
**Statut global :** E0 terminé et validé ; **E1 livré et testé**. E2 non démarré (attente de revue E1).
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
| E1 | Socle technique : POM, profils, Flyway, enveloppe/erreurs, `requestId`, OpenAPI, sécurité de base, health, Testcontainers | `TESTÉ` — en attente de revue | `mvn verify` vert (24 tests) + démarrage réel vérifié (health 200, 401 RFC 9457, OpenAPI 200, V1 appliquée). |
| E2 | Modèle identité : migrations V2–V14, entités, repositories, seeds, bootstrap admin | `À FAIRE` | Dépend de la revue E1 et de B-01/B-02/B-03/B-07/B-13 (validées). |
| E3 | Login / JWT / refresh rotatif / rate limit / verrouillage / audit auth | `À FAIRE` | Dépend de E2. |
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
| Tests unitaires et d'intégration Testcontainers | `src/test/java` | `TESTÉ` — 24 tests verts |

### 3.2 Constats sur l'environnement et le dépôt existant

| Élément | Constat | Conséquence |
|---|---|---|
| Java | OpenJDK/Microsoft JDK 21.0.12 présent ; `JAVA_HOME` requis pour le wrapper. | Conforme à l'exigence Java 21. |
| Maven | Wrapper Maven 3.10.2. | Conforme. |
| Compilation | `mvnw compile` réussit. | Base saine. |
| Tests | `mvnw verify` vert : 24 tests, dont intégration Testcontainers PostgreSQL 18.4. | E1 vérifié. |
| PostgreSQL | PostgreSQL 18.4 installé, service `postgresql-x64-18` démarré ; version 18.4 utilisée aussi dans Testcontainers. | Version cible : PostgreSQL 18.4. |
| Docker | Démon Docker 29.7.2 vérifié ; image `postgres:18.4-alpine` utilisée par les tests. | Testcontainers opérationnel. |
| Git | Dépôt initialisé sur `main` le 2026-11-30 ; commit E0 créé. | Règle « même commit » applicable. |
| POM | Spring Boot 4.2.0, starters modulaires, Springdoc 3.2.1 ; driver PostgreSQL, Flyway PostgreSQL, Testcontainers 2.0.5, BouncyCastle 1.80, mail, configuration-processor ; GraphQL codegen et Lombok retirés. | E1 propre. |
| Package | `com.ong.se` ; application `SeBackendApplication`. | B-14 appliquée. |
| Configuration | `application.yml`, `application-local.yml`, `application-test.yml` ; `.env.example` sans secret. | E1 livré. |
| Migrations | `V1__create_organizations.sql` appliquée sur base vide, validée par `ddl-auto=validate`. | E1 vérifié. |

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

---

## 4. Décisions bloquantes — état

Toutes les décisions ci-dessous ont été **validées le 2026-11-30** et sont intégrées au cadrage et aux ADR. B-01 à B-03, B-07 et B-13 seront appliquées en E2 ; B-05, B-06 et B-14 le sont déjà dans le socle E1.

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

**Décisions validées : E1 peut être revu, E2 peut démarrer après revue de E1.**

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
| Référentiels | `GET` régions / départements / communes / villages | E2 (lecture) |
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

---

## 8. Tests et qualité — état

| Élément | État |
|---|---|
| Compilation | `mvnw verify` OK : `BUILD SUCCESS`, 24 tests, 0 échec, 0 erreur. |
| Tests existants (E1) | 24 tests verts : `PageRequestFactoryTest` (5), `ProblemDetailsFactoryTest` (2), `RequestContextFilterTest` (4), `SortWhitelistTest` (6), `HealthControllerIntegrationTest` (4), `SeBackendApplicationTests` (3). |
| Intégration | Testcontainers PostgreSQL `postgres:18.4-alpine` via `PostgresIntegrationTest` ; `ddl-auto=validate` vérifie le schéma Flyway. |
| Couverture cible | Priorité aux règles de sécurité (auth, RBAC, périmètres, audit) à partir de E3/E5 ; mesure à instrumenter en E8. |
| Outils en place | JUnit 5, Mockito, Spring Boot Test, MockMvc, Testcontainers PostgreSQL. |
| Definition of Done | Compile + tests verts + OpenAPI + audit + mise à jour de ce fichier, dans le même commit. |

**Vérifications manuelles E1 (2026-11-30) :** health 200 avec enveloppe ; `GET /api/v1/users` sans jeton → 401 `application/problem+json` (`UNAUTHENTICATED`) ; `/v3/api-docs` → 200 ; Flyway V1 `success=t` sur base vide.

---

## 9. Risques et points ouverts

| Risque / point | Impact | Action |
|---|---|---|
| Décisions B-01 à B-14 | **Levé** : validées le 2026-11-30. | Appliquer B-01/B-02/B-03/B-07/B-13 en E2 ; B-06/B-10/B-12 en E3/E5. |
| Dépôt Git | **Levé** : initialisé, commit E0 ; E1 au commit suivant. | Maintenir la règle « même commit » code + suivi. |
| Matrice de permissions non signée | Seeds et tests à refaire | Validation métier/sécurité avant E2 (seeds V12/V13). |
| Compatibilité Spring Boot 4.2.0 / Springdoc 3.2.1 / Jackson 3 / Security 7 | **Levé en E1** : démarrage réel et tests verts. | Surveiller les montées de version mineures. |
| Docker/Testcontainers | **Levé** : Docker 29.7.2, `postgres:18.4-alpine`. | Garder l'image figée en CI. |
| Absence de fournisseur SMTP | Reset/invitation non testables en réel | Fournir un SMTP de dev en E4 ; ne jamais logger les jetons. |
| Version PostgreSQL cible | **Figée** : 18.4 (local et Testcontainers). | Aligner la CI. |
| MFA reporté | Écart possible avec la recette | Décision B-11 explicite, risque accepté (P1). |
| Mot de passe local `postgres` inconnu | Tests manuels hors conteneur impossibles | Utiliser Testcontainers ou un conteneur dédié à credentials explicites. |

---

## 10. Prochaines actions

1. **Utilisateur :** revoir et accepter E1 (socle technique, API commune, sécurité de base, Flyway V1).
2. **Après acceptation E1 — E2 uniquement :** migrations V2–V14, entités et repositories, seeds permissions/rôles (B-07/B-13), bootstrap admin (B-04), tests de contraintes, `ddl-auto=validate` maintenu.
3. **E3 :** login JWT RS256 (B-06), refresh opaque rotatif, rate limiting, verrouillage, audit d'authentification.
4. **E5/E6 :** RBAC contextualisé (B-01/B-02/B-03/B-09/B-12), invariant dernier administrateur (B-10).
5. **Ne pas démarrer** M1–M10 avant validation du socle (E8).

---

## 11. Journal des modifications

| Date | Lot | Changement | Auteur |
|---|---|---|---|
| 2026-11-30 | E0 | Lecture complète des deux PDF, analyse croisée, création du document de cadrage, des ADR et de ce suivi. Aucun code métier. | Agent |
| 2026-11-30 | E0 | Validation des décisions B-01 à B-14 ; ADR passés en « Accepté » ; `git init` sur `main` et commit `docs(e0)`. | Agent / Utilisateur |
| 2026-11-30 | E1 | Socle technique : POM nettoyé (Boot 4.2.0, Java 21, PostgreSQL, Flyway, Testcontainers, Argon2), profils `application*.yml` + `.env.example`, Flyway V1 `organizations`, enveloppe `data`/`meta`, pagination 0-based plafonnée, tri sur liste blanche, erreurs RFC 9457 (`code`, `requestId`, `timestamp`, `fieldErrors`), filtre `X-Request-Id`/`X-Correlation-Id`, sécurité sans état refus par défaut + CSRF off (B-05) + CORS restrictif, OpenAPI/Swagger, `GET /api/v1/health`, 24 tests dont intégration Testcontainers PostgreSQL 18.4. `mvn verify` vert ; smoke test réel (health 200, 401 RFC 9457, OpenAPI 200, V1 `success=t`). | Agent |
