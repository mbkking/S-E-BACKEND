# Suivi d'avancement — Plateforme Suivi-Évaluation (backend)

**Projet :** plateforme de suivi-évaluation ONG — backend `S-E-backend`
**Lot courant :** E0 — Cadrage du socle commun (Module 0)
**Dernière mise à jour :** 2026-11-30
**Statut global :** E0 livré, **en attente de validation des décisions bloquantes**. Aucun développement E1+ autorisé avant validation.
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
| E0 | Cadrage, synthèse croisée, matrice de traçabilité, architecture, modèle de données, plan Flyway, plan d'incréments | `LIVRÉ` — en attente de validation | `docs/cadrage/MODULE_0_CADRAGE.md`, `docs/adr/*.md`, ce fichier. Aucun code métier écrit. |
| E1 | Socle technique : POM, profils, Flyway, enveloppe/erreurs, `requestId`, OpenAPI, sécurité de base, health, Testcontainers | `BLOQUÉ` | Dépend de la validation E0 et des décisions B-01 à B-14. |
| E2 | Modèle identité : migrations V1–V14, entités, repositories, seeds, bootstrap admin | `BLOQUÉ` | Dépend de E1 et de B-01/B-02/B-03/B-07/B-13. |
| E3 | Login / JWT / refresh rotatif / rate limit / verrouillage / audit auth | `BLOQUÉ` | Dépend de E2 et de B-05/B-06/B-09/B-10. |
| E4 | Cycle de vie session et mot de passe (`logout`, reset, change, `me`) | `BLOQUÉ` | Dépend de E3 et de B-04. |
| E5 | RBAC + périmètres, refus par défaut, anti-IDOR | `BLOQUÉ` | Dépend de E2/E3 et de B-02/B-03/B-09/B-12. |
| E6 | Administration utilisateurs / rôles / permissions / affectations | `BLOQUÉ` | Dépend de E5 et de B-07/B-08/B-10/B-13. |
| E7 | Audit : consultation, filtres, immuabilité, minimisation | `BLOQUÉ` | Dépend de E2/E6 et de D-05. |
| E8 | Durcissement et recette du socle | `BLOQUÉ` | Dépend de E3–E7. |
| E9 (P1) | Compléments : invitations, appareils, MFA, délégations, sessions avancées | `HORS LOT` du socle | Dépend de E8 et de B-11. |
| M1–M10 | Modules métier | `HORS LOT` | Interdit avant validation du socle. |

---

## 3. E0 — Travaux réalisés

### 3.1 Livrables

| Livrable | Emplacement | Statut |
|---|---|---|
| Synthèse croisée chapitres 0 et 1 | `docs/cadrage/MODULE_0_CADRAGE.md` §1 | `LIVRÉ` |
| Matrice de traçabilité (C, A, U, D, X) | `docs/cadrage/MODULE_0_CADRAGE.md` §2 | `LIVRÉ` |
| Matrice de permissions indicative | `docs/cadrage/MODULE_0_CADRAGE.md` §3 | `LIVRÉ` — non signée métier |
| Ambiguïtés et décisions B-01 à B-14 | `docs/cadrage/MODULE_0_CADRAGE.md` §4 | `LIVRÉ` — en attente d'arbitrage |
| Architecture modulaire et arborescence cible | `docs/cadrage/MODULE_0_CADRAGE.md` §5 | `LIVRÉ` |
| Modèle de données initial | `docs/cadrage/MODULE_0_CADRAGE.md` §6 | `LIVRÉ` |
| Plan des migrations Flyway V1–V14 | `docs/cadrage/MODULE_0_CADRAGE.md` §7 | `LIVRÉ` |
| Plan des incréments E0–E9 | `docs/cadrage/MODULE_0_CADRAGE.md` §8 | `LIVRÉ` |
| Stratégie de tests | `docs/cadrage/MODULE_0_CADRAGE.md` §9 | `LIVRÉ` |
| ADR courts (choix structurants) | `docs/adr/ADR-0001` à `ADR-0008` | `LIVRÉ` — statut « Proposé » |
| Suivi d'avancement | `SUIVI_AVANCEMENT.md` | `LIVRÉ` |

### 3.2 Constats sur l'environnement et le dépôt existant

| Élément | Constat | Conséquence |
|---|---|---|
| Java | OpenJDK/Microsoft JDK 21.0.12 présent ; `JAVA_HOME` requis pour le wrapper. | Conforme à l'exigence Java 21. |
| Maven | Wrapper Maven 3.10.2. | Conforme. |
| Compilation | `mvnw compile` réussit. | Base saine. |
| Tests | `mvnw test` échoue : aucune URL de datasource, aucun driver PostgreSQL. | À corriger en E1 (datasource + Testcontainers). |
| PostgreSQL | PostgreSQL 18.4 installé, service `postgresql-x64-18` démarré. | Utilisable en local ; version cible à figer. |
| Docker | CLI Docker présente ; disponibilité du démon non vérifiée. | À vérifier avant Testcontainers (E1). |
| Git | Dépôt **non initialisé**. | Bloque la règle « même commit » ; décision d'initialisation à confirmer avant E1. |
| POM | Spring Boot 4.2.0, starters modulaires, Springdoc 3.2.1, plugin GraphQL codegen inutilisé, pas de driver PostgreSQL, pas de Testcontainers, pas d'Argon2/BouncyCastle, pas de mail. | Nettoyage et ajouts à faire en E1, après validation. |
| Package | `com.example.S.E_backend` (majuscules + underscore). | Renommage proposé `com.ong.se` (B-14). |
| Configuration | `application.properties` ne contient que `spring.application.name`. | Profils et configuration à créer en E1. |
| Migrations | Répertoire `src/main/resources/db/migration` existant mais vide. | Emplacement Flyway conforme. |

---

## 4. Décisions bloquantes — état

Toutes les décisions ci-dessous sont **en attente** ; aucune n'est appliquée dans le code.

| ID | Sujet | Proposition par défaut | Statut |
|---|---|---|---|
| B-01 | Modèle d'organisation | Table `organizations` minimale, mono-tenant par défaut | En attente |
| B-02 | Représentation des zones | Référentiels normalisés `regions → departments → communes → villages`, une seule zone par affectation | En attente |
| B-03 | Ancrage projet | Table `projects` minimale comme ancre de périmètre, sans API métier | En attente |
| B-04 | Création de compte | Mot de passe temporaire + changement obligatoire (MVP), invitations en P1 | En attente |
| B-05 | Transport du refresh token | Body JSON, API-first, pas de cookie, CSRF désactivé et justifié | En attente |
| B-06 | Algorithme JWT | RS256, clés hors dépôt, `kid`, rotation documentée | En attente |
| B-07 | Permissions administrables | Catalogue en lecture seule seedé, rôles système protégés | En attente |
| B-08 | Statut via `PATCH /users` | Statut modifiable uniquement par commandes dédiées | En attente |
| B-09 | Accès ADMIN aux métadonnées projet | Permission bornée `project:read_metadata`, sans accès métier | En attente |
| B-10 | Dernier administrateur | Invariant : impossible de retirer le dernier porteur du droit d'administration des rôles | En attente |
| B-11 | MFA | Reporté en P1 après E8 | En attente |
| B-12 | Politique 403/404 | 403 droit manquant sur ressource connue ; 404 hors périmètre/inconnue | En attente |
| B-13 | Codes de rôles | `ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL` | En attente |
| B-14 | Package / nommage | `com.ong.se` | En attente |

**Tant que ces décisions ne sont pas validées, E1 ne démarre pas.**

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
| Compilation | `mvnw compile` OK (baseline). |
| Tests existants | `ApplicationTests` échoue faute de datasource — sera corrigé en E1 avec PostgreSQL/Testcontainers. |
| Couverture cible | À définir en E1 ; priorité aux règles de sécurité (auth, RBAC, périmètres, audit). |
| Outils prévus | JUnit 5, Mockito, Spring Boot Test, MockMvc, Testcontainers PostgreSQL. |
| Definition of Done | Compile + tests verts + OpenAPI + audit + mise à jour de ce fichier, dans le même commit. |

---

## 9. Risques et points ouverts

| Risque / point | Impact | Action |
|---|---|---|
| Décisions B-01 à B-14 non validées | Blocage total de E1/E2 | Obtenir l'arbitrage avant tout code. |
| Dépôt Git non initialisé | Pas de commits, pas de traçabilité | Décider de `git init` avant E1. |
| Matrice de permissions non signée | Seeds et tests à refaire | Validation métier/sécurité. |
| Compatibilité Spring Boot 4.2.0 / Springdoc 3.2.1 / starters modulaires | Échec runtime possible | Vérifier au démarrage E1. |
| Docker/Testcontainers non vérifié | Tests d'intégration bloqués | Vérifier le démon en E1. |
| Absence de fournisseur SMTP | Reset/invitation non testables en réel | Fournir un SMTP de dev ; ne jamais logger les jetons. |
| Version PostgreSQL cible non figée | Écarts local/CI | Figer la version et l'utiliser dans Testcontainers. |
| MFA reporté | Écart possible avec la recette | Décision B-11 explicite et risque accepté. |

---

## 10. Prochaines actions

1. **Utilisateur :** valider ou amender les décisions B-01 à B-14 (voir §4 et `docs/cadrage/MODULE_0_CADRAGE.md` §12).
2. **Utilisateur :** confirmer l'initialisation Git et le renommage de package.
3. **Équipe :** passer les ADR de « Proposé » à « Accepté » selon les arbitrages.
4. **E1 uniquement après validation :** nettoyage POM, profils de configuration, Flyway V1, enveloppe/erreurs/`requestId`, OpenAPI, sécurité de base, health, Testcontainers, premier `mvn verify` vert.

---

## 11. Journal des modifications

| Date | Lot | Changement | Auteur |
|---|---|---|---|
| 2026-11-30 | E0 | Lecture complète des deux PDF, analyse croisée, création du document de cadrage, des ADR et de ce suivi. Aucun code métier. | Agent |
