<!-- Document ARCHITECTURE.md : description de l'architecture, des technologies et du role des dossiers/fichiers du backend S&E. -->
# Architecture du projet S&E Backend

## 1. Objectif du document

Ce document explique l'architecture du backend, les technologies utilisées, et le rôle des dossiers/fichiers. Il sert de point d'entrée pour comprendre le code avant de modifier ou tester une fonctionnalité.

## 2. Vue d'ensemble

Le projet est un **backend API** pour la plateforme S&E (Suivi & Évaluation) d'une ONG. Il couvre le **Module 0 (socle)** ainsi que les **Modules M1 à M11** du catalogue API :

- **Chapitre 0 — Conventions et contrats communs** : enveloppe de réponse, pagination, erreurs RFC 9457, sécurité, OpenAPI, traçabilité.
- **Chapitre 1 — Socle** : authentification, utilisateurs, rôles, permissions, référentiels géographiques, audit.
- **M1–M11** : projets/programmes, cadre logique, indicateurs, formulaires/collecte/sync, suivi d'exécution, tableaux de bord, évaluations, bénéficiaires, risques, gestion documentaire, services transversaux (voir `SUIVI_AVANCEMENT.md` pour le statut lot par lot).

Le backend expose des API REST consommées par un frontend (Angular prévu côté cahier des charges), avec Swagger/OpenAPI pour la documentation et les tests manuels.

## 3. Technologies utilisées et pourquoi

| Technologie | Rôle | Pourquoi |
|---|---|---|
| **Java 21** | Langage principal | Version LTS moderne, support long terme, records, pattern matching, bonnes performances. |
| **Spring Boot 4.2.0** | Framework applicatif | Démarrage rapide, auto-configuration, écosystème mature pour API REST, sécurité, JPA, tests. |
| **Spring Web** | API REST | Contrôleurs HTTP, sérialisation JSON, validation, gestion des réponses. |
| **Spring Security** | Sécurité | Authentification JWT, autorisation par permissions (`@PreAuthorize`), deny-by-default, CORS. |
| **Spring Data JPA / Hibernate** | Accès aux données | Mapping objet-relationnel, repositories, requêtes typées, intégration transactionnelle. |
| **PostgreSQL 18.4** | Base de données | SGBD relationnel robuste, contraintes, index, JSONB si besoin, adapté aux données métier/audit. |
| **Flyway** | Migrations DB | Versionne le schéma SQL (V1..Vn), applique les changements de façon reproductible et traçable. |
| **Jakarta Validation** | Validation entrées | Valide les DTO de requête (`@NotBlank`, `@Email`, etc.) avant la logique métier. |
| **JWT (Nimbus JOSE + JWT)** | Jeton d'accès | Access token court stateless signé RS256 ; le backend vérifie la signature sans session serveur. |
| **Argon2id** | Hachage mots de passe | Algorithme robuste recommandé pour les mots de passe, résistant aux attaques GPU/ASIC. |
| **OpenAPI / SpringDoc** | Documentation API | Génère `/v3/api-docs` et Swagger UI ; permet de tester les endpoints depuis le navigateur. |
| **JUnit 5** | Tests | Framework de test standard Java. |
| **Mockito** | Mocks unitaires | Isole une classe en simulant ses dépendances. |
| **Spring Boot Test / MockMvc** | Tests intégration | Teste les contrôleurs, sécurité, validation, sérialisation avec contexte Spring. |
| **Testcontainers (PostgreSQL)** | Base de test réelle | Lance un vrai PostgreSQL en conteneur pour les tests d'intégration ; évite les faux positifs d'une base H2. |
| **JaCoCo** | Couverture | Mesure la couverture de tests et produit un rapport HTML. |
| **Maven / Maven Wrapper** | Build | Gestion dépendances, compilation, tests, packaging. Le wrapper (`mvnw`, `mvnw.cmd`) évite d'installer Maven manuellement. |

## 4. Architecture globale

### 4.1 Choix architectural

Le projet suit **ADR-0001 : monolithe modulaire organisé par fonctionnalité**.

- **Monolithe modulaire** : une seule application déployable, mais découpée en modules métier/techniques clairs.
- **Par fonctionnalité** : les classes sont regroupées par domaine (`identity`, `audit`, `reference`...) plutôt que par couche technique globale.
- **Règle de dépendance** : `api -> application -> domain`, `infrastructure -> domain`. Les contrôleurs ne contiennent pas de règle métier. Les entités JPA ne sont pas exposées directement.
- **DTO en entrée/sortie** : les objets API sont séparés des entités de persistance.

### 4.2 Flux d'une requête

1. **Client** appelle un endpoint HTTP (Swagger, frontend, Postman).
2. **RequestContextFilter** ajoute/propulse le `requestId` et le contexte de requête.
3. **Spring Security / JwtAuthenticationFilter** vérifie le JWT Bearer, charge l'identité et les autorités.
4. **Controller** (`api`) reçoit le DTO, valide (`@Valid`), vérifie le droit (`@PreAuthorize`), appelle le service.
5. **Service** (`application`) applique les règles métier, contrôle le périmètre, appelle les repositories/ports.
6. **Repository/Domain/Infrastructure** lit ou écrit en base via JPA/Flyway schema.
7. **Réponse** : succès enveloppé en `ApiResponse<T>` avec `data` + `meta`. Erreur transformée en ProblemDetail RFC 9457 par `GlobalExceptionHandler`.

## 5. Structure des dossiers racine

| Dossier/Fichier | Rôle |
|---|---|
| `.github/` | Fichiers liés à GitHub/outillage. Contient ici un sous-dossier `modernize/` utilisé par des outils d'assistance. |
| `.mvn/` | Configuration du Maven Wrapper (version/propriétés du wrapper). |
| `docs/` | Documentation projet : ADR, cadrage, recette, sécurité, OpenAPI exporté. |
| `src/` | Code source principal et tests. |
| `.env.example` | Exemple de variables d'environnement pour démarrer localement sans commiter de secrets. |
| `.gitattributes` | Règles Git pour les attributs de fichiers (fin de ligne, diff, etc.). |
| `.gitignore` | Fichiers/dossiers exclus de Git (target, logs, IDE, secrets, etc.). |
| `Cahier_des_charge.pdf` | Référence métier/fonctionnelle (document source). |
| `Catalogue_API.pdf` | Référence catalogue API (document source). |
| `HELP.md` | Aide Spring Boot générée/utilitaire. |
| `mvnw` / `mvnw.cmd` | Scripts Maven Wrapper Linux/macOS et Windows. |
| `pom.xml` | Configuration Maven : dépendances, plugins, version Java, build, JaCoCo, Surefire. |
| `SUIVI_AVANCEMENT.md` | Journal de suivi des lots, décisions, risques, validations et actions restantes. |

## 6. Code source Java (`src/main/java/com/ong/se`)

### 6.1 `SeBackendApplication.java`
Point d'entrée Spring Boot. Lance l'application et scanne la configuration/propriétés.

### 6.2 `audit/` — Traçabilité technique

Rôle : écrire et lire les événements d'audit de façon fiable.

| Chemin | Rôle |
|---|---|
| `audit/AuditService.java` | Service central d'audit. Écrit les événements (append-only) et expose la consultation. Utilisé par les services métier pour tracer les actions sensibles. |
| `audit/domain/AuditEvent.java` | Entité JPA représentant un événement d'audit (acteur, action, entité, résultat, date, requestId, etc.). |
| `audit/infrastructure/AuditEventRepository.java` | Repository JPA pour persister/rechercher les événements d'audit. |

### 6.3 `common/` — Briques transverses

Rôle : fournir les contrats et utilitaires partagés par tous les modules. Aucun métier fonctionnel spécifique ici.

#### `common/api/`
| Fichier | Rôle |
|---|---|
| `ApiResponse.java` | Format standard de réponse succès : `data` + `meta`. |
| `ApiResponseFactory.java` | Fabrique des réponses API cohérentes. |
| `PageMeta.java` | Métadonnées de pagination (page, size, total, etc.). |
| `PageRequestFactory.java` | Construit un `Pageable` sûr à partir des paramètres page/size/sort. |
| `PageResponse.java` | Format standard des réponses paginées. |

#### `common/config/`
| Fichier | Rôle |
|---|---|
| `ClockConfig.java` | Fournit un `Clock` injectable pour maîtriser le temps (utile en tests). |
| `CorsConfig.java` | Configuration CORS (origines autorisées, méthodes, headers). |
| `CorsProperties.java` | Propriétés CORS lues depuis `application.yml`/env. |
| `OpenApiConfig.java` | Configuration OpenAPI/Swagger (métadonnées, schémas sécurité, etc.). |

#### `common/error/`
| Fichier | Rôle |
|---|---|
| `ApiException.java` | Exception applicative de base avec code d'erreur/statut. |
| `ConflictException.java` | Erreur 409 (conflit métier). |
| `ErrorCode.java` | Enum/listing des codes d'erreur applicatifs stables. |
| `FieldErrorItem.java` | Détail d'erreur de validation par champ. |
| `ForbiddenException.java` | Erreur 403. |
| `GlobalExceptionHandler.java` | Intercepte les exceptions et les convertit en ProblemDetail RFC 9457 uniforme. |
| `NotFoundException.java` | Erreur 404. |
| `ProblemDetailsFactory.java` | Construit les objets ProblemDetail avec code, requestId, champs invalides. |
| `ProblemDetailsWriter.java` | Écrit les ProblemDetail dans la réponse HTTP (notamment pour sécurité/filter). |
| `TooManyRequestsException.java` | Erreur 429. |
| `UnauthorizedException.java` | Erreur 401. |
| `ValidationException.java` | Erreur 400 de validation métier/applicative. |

#### `common/security/`
| Fichier | Rôle |
|---|---|
| `AuthenticatedUser.java` | Représentation de l'utilisateur authentifié dans le contexte Spring Security. |
| `AuthorizationSnapshot.java` | Vue des droits/versions d'autorisation utilisés pour décider l'accès. |
| `InMemoryRateLimiter.java` | Limitation de débit en mémoire (protection brute force / abus simple). |
| `JwtAuthenticationFilter.java` | Filtre qui lit le Bearer token, valide le JWT et alimente le SecurityContext. |
| `JwtConfig.java` | Configuration des beans JWT (encoder/decoder, clés). |
| `JwtKeyLoader.java` | Charge ou génère les clés JWT selon la configuration. |
| `JwtKeyPair.java` | Porte la paire de clés publique/privée JWT. |
| `JwtProperties.java` | Propriétés JWT (TTL, issuer, clés, etc.). |
| `JwtTokenService.java` | Crée/valide les access tokens JWT. |
| `PermissionEvaluator.java` | Aide à évaluer les permissions côté sécurité. |
| `RestAccessDeniedHandler.java` | Retourne une erreur 403 JSON/ProblemDetail quand l'accès est refusé. |
| `RestAuthenticationEntryPoint.java` | Retourne une erreur 401 JSON/ProblemDetail quand l'utilisateur n'est pas authentifié. |
| `ScopeGuard.java` | Contrôle ABAC/périmètre (organisation, projet, zone) pour empêcher l'accès hors périmètre. |
| `SecurityConfig.java` | Configuration centrale Spring Security : stateless, endpoints publics/protégés, filtres, CORS, CSRF. |
| `ZoneScope.java` | Modélise un périmètre géographique (région/département/commune/village). |

#### `common/web/`
| Fichier | Rôle |
|---|---|
| `ClientInfo.java` | Extrait des infos client (IP/User-Agent) pour audit/rate limit. |
| `RequestContext.java` | Porte le contexte de requête (requestId, etc.). |
| `RequestContextFilter.java` | Initialise le requestId/correlation au début de chaque requête HTTP. |
| `SortWhitelist.java` | Sécurise le tri en n'autorisant que des champs explicitement permis. |

### 6.4 `health/` — Disponibilité technique

| Fichier | Rôle |
|---|---|
| `HealthController.java` | Endpoint simple `GET /api/v1/health` pour vérifier que le service répond. |
| `HealthResponse.java` | DTO de réponse santé. |

### 6.5 `identity/` — Authentification, utilisateurs, rôles, permissions

Rôle : cœur du Module 0. Gère connexion, jetons, mots de passe, comptes, rôles, affectations, permissions, audit associé.

#### `identity/api/` (contrôleurs REST)
| Fichier | Rôle |
|---|---|
| `AuthController.java` | Endpoints login/refresh/logout/me. |
| `PasswordController.java` | Endpoints forgot-password/reset-password/change-password. |
| `UserAdministrationController.java` | Endpoints admin utilisateurs : liste, création, détail, update, activate/deactivate/unlock, assign/revoke role. |
| `RoleController.java` | Endpoints admin rôles : liste, création, détail, update, remplacement permissions. |
| `PermissionController.java` | Endpoint lecture catalogue permissions. |
| `AuditController.java` | Endpoints consultation journal d'audit (read-only). |

#### `identity/api/dto/`
DTO d'entrée/sortie API. Ils isolent l'API des entités JPA.
Exemples : `LoginRequest`, `TokenResponse`, `MeResponse`, `CreateUserRequest`, `UserDetail`, `RoleDetail`, `AuditEventView`, etc.

#### `identity/application/` (services métier)
| Fichier | Rôle |
|---|---|
| `AuthService.java` | Logique de login/refresh/logout, sessions, émission tokens. |
| `PasswordService.java` | Logique forgot/reset/change password, tokens de reset, révocation sessions. |
| `CurrentUserService.java` | Récupère l'utilisateur courant et construit `/me`. |
| `UserAdministrationService.java` | Règles admin utilisateurs (création, profil, activation/désactivation, unlock). |
| `RoleAdministrationService.java` | Règles admin rôles et permissions de rôle. |
| `RoleAssignmentService.java` | Affectation/retrait de rôles contextualisés. |
| `PermissionCatalogService.java` | Lecture du catalogue de permissions. |
| `UserAuthorizationService.java` | Calcule permissions effectives/autorisations utilisateur. |
| `AuthorizationVersionService.java` | Incrémente `authzVersion` quand les droits changent. |
| `PerimeterScopeGuard.java` | Implémentation métier du contrôle de périmètre organisation/projet/zone. |
| `LastRoleAdministratorGuard.java` | Protège le dernier administrateur actif (B-10). |
| `SessionRevocationService.java` | Révoque sessions/refresh tokens selon les événements sécurité. |
| `PasswordPolicy.java` | Vérifie la politique de mot de passe. |
| `TokenHasher.java` | Hash les tokens opaques avant stockage (refresh/reset). |
| `AuthProperties.java` / `AuthResult.java` / `PasswordResult.java` / `AssignmentViews.java` | Objets support de config/résultats/mapping. |

#### `identity/domain/` (entités métier)
| Fichier | Rôle |
|---|---|
| `User.java` | Compte utilisateur (email, nom, hash mot de passe, état, authzVersion...). |
| `Role.java` | Rôle (code, nom, système/personnalisé, permissions). |
| `Permission.java` | Permission atomique `resource:action`. |
| `UserRoleAssignment.java` | Affectation d'un rôle à un utilisateur dans un périmètre donné. |
| `AuthSession.java` | Session d'authentification. |
| `RefreshToken.java` | Refresh token opaque (stocké hashé), rotation/révocation. |
| `PasswordResetToken.java` | Token de réinitialisation mot de passe (hashé, TTL, usage unique). |
| `LoginAttempt.java` | Tentatives de connexion / verrouillage / rate limiting persistant. |

#### `identity/infrastructure/`
| Dossier/Fichier | Rôle |
|---|---|
| `bootstrap/` | Création optionnelle d'un premier admin/organisation au démarrage (`BOOTSTRAP_*`). |
| `mail/` | Contrat et implémentation d'envoi mail reset mot de passe (SMTP ou noop selon config). |
| `persistence/` | Repositories JPA des entités identity. |
| `security/PasswordEncoderConfig.java` | Configure l'encodeur Argon2id. |

### 6.6 `organization/` — Référentiel organisation

Rôle : représenter l'organisation (périmètre haut niveau). Module simple pour l'instant.

| Fichier | Rôle |
|---|---|
| `domain/Organization.java` | Entité organisation. |
| `infrastructure/OrganizationRepository.java` | Accès DB organisations. |

### 6.7 `project/` — Ancre projet (périmètre)

Rôle : référence minimale de projet pour le périmètre des affectations Module 0. Ce n'est pas encore le module métier projet complet.

| Fichier | Rôle |
|---|---|
| `domain/ProjectRef.java` | Référence projet minimale (id, code, nom, organisation). |
| `infrastructure/ProjectRefRepository.java` | Accès DB projets référentiels. |

### 6.8 `reference/` — Référentiels géographiques

Rôle : exposer les référentiels géographiques en lecture seule (région, département, commune, village).

| Dossier/Fichier | Rôle |
|---|---|
| `api/ReferentialController.java` | Endpoints GET read-only pour les 4 niveaux géographiques. |
| `api/dto/*View.java` | DTO de sortie des référentiels. |
| `application/ReferentialQueryService.java` | Logique de lecture/pagination/filtre/tri. |
| `domain/*.java` | Entités géographiques. |
| `infrastructure/persistence/*Repository.java` | Repositories JPA avec filtres/pagination. |

## 7. Ressources (`src/main/resources`)

| Chemin | Rôle |
|---|---|
| `application.yml` | Configuration par défaut (DB, Flyway, JPA, CORS, JWT, auth, mail, bootstrap, actuator, Swagger). |
| `application-local.yml` | Surcharges locales/dev. |
| `application-test.yml` | Surcharges pour tests. |
| `db/migration/V*.sql` | Migrations Flyway ordonnées. Elles créent le schéma, contraintes, index, seeds de permissions/rôles. |
| `security/password-denylist.txt` | Liste de mots de passe interdits/faibles utilisée par la politique mot de passe. |

### 7.1 Rôle des migrations Flyway

| Migration | Rôle |
|---|---|
| `V1__create_organizations.sql` | Table organisations. |
| `V2__create_reference_geography.sql` | Tables régions/départements/communes/villages. |
| `V3__create_projects_scope_anchor.sql` | Table projet de référence pour périmètre. |
| `V4__create_users.sql` | Table utilisateurs. |
| `V5__create_roles_permissions.sql` | Tables rôles, permissions, rôle-permission. |
| `V6__create_user_role_assignments.sql` | Affectations utilisateur-rôle-périmètre. |
| `V7__create_auth_sessions_refresh_tokens.sql` | Sessions et refresh tokens. |
| `V8__create_password_reset_tokens.sql` | Tokens reset mot de passe. |
| `V9__create_login_attempts.sql` | Tentatives login/anti-bruteforce. |
| `V10__create_audit_events.sql` | Table audit append-only. |
| `V11__create_audit_immutability.sql` | Protection immutabilité audit (trigger/règles DB). |
| `V12__seed_permissions.sql` | Seed catalogue permissions. |
| `V13__seed_system_roles.sql` | Seed rôles système et leurs permissions. |
| `V14__create_indexes_and_constraints.sql` | Index/contraintes complémentaires. |

## 8. Tests (`src/test/java/com/ong/se`)

### 8.1 Organisation

- **Tests unitaires** : classes `*Test` ciblant une logique isolée (ex. `PasswordPolicyTest`, `SortWhitelistTest`).
- **Tests d'intégration** : classes `*IntegrationTest` démarrant Spring + PostgreSQL Testcontainers + MockMvc.
- **Support test** : `support/PostgresIntegrationTest` fournit un conteneur PostgreSQL partagé pour les tests.

### 8.2 Dossiers de tests

| Dossier | Rôle |
|---|---|
| `common/api` | Tests pagination/enveloppe. |
| `common/error` | Tests format ProblemDetail. |
| `common/security` | Tests JWT, rate limit, clés, scope. |
| `common/web` | Tests request context, tri whitelist. |
| `health` | Test endpoint santé. |
| `identity` | Tests auth, admin users/roles, RBAC, audit, bootstrap, OpenAPI auth/admin. |
| `identity/application` | Tests unitaires services/policies. |
| `persistence` | Tests Flyway, modèle identité, seeds, contraintes schéma. |
| `reference` | Tests endpoints référentiels read-only. |
| `support` | Base Testcontainers partagée. |

## 9. Documentation (`docs/`)

| Dossier/Fichier | Rôle |
|---|---|
| `docs/adr/` | Architecture Decision Records : décisions techniques validées (JWT, Flyway, RBAC, audit, etc.). |
| `docs/cadrage/MODULE_0_CADRAGE.md` | Cadrage fonctionnel/technique du Module 0 (périmètre, lots E0-E8, critères). |
| `docs/openapi/openapi.json` | Export OpenAPI généré pour import Swagger/Postman. |
| `docs/recette/` | Dossiers de recette E8 : inventaire endpoints, checklist ASVS/API Top 10, matrice permissions, runbook backup/restore. |
| `docs/security/JWT_KEYS.md` | Notes de gestion/configuration des clés JWT. |

## 10. Conventions importantes du projet

- **Enveloppe API** : succès = `data` + `meta.requestId` + `meta.timestamp`.
- **Erreur API** : RFC 9457 ProblemDetail + `code` applicatif + `fieldErrors`.
- **Sécurité** : deny-by-default, autorisation serveur obligatoire, pas de secret en log.
- **Audit** : actions sensibles tracées, audit append-only.
- **Pas de suppression physique** des comptes utilisateurs (désactivation).
- **DTO séparés des entités** : jamais exposer une entité JPA directement.
- **Migrations Flyway** : toute évolution de schéma passe par une nouvelle migration ; ne pas modifier une migration déjà appliquée en environnement partagé.
- **Commentaires** : règle demandée par l'utilisateur — pas de commentaires inline, un seul commentaire clair en tête de chaque fichier.

## 11. Commandes utiles

```powershell
# Compiler
$env:JAVA_HOME='C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot'
.\mvnw.cmd -DskipTests compile

# Lancer les tests
.\mvnw.cmd test

# Vérification complète (tests + JaCoCo)
.\mvnw.cmd verify

# Démarrer l'application
.\mvnw.cmd spring-boot:run
```

## 12. Points d'attention

- Les migrations Flyway V1-V14 ont été modifiées pour la règle "commentaire de tête uniquement" : sur une base déjà migrée, utiliser `flyway:repair` ou recréer la base dev.
- `springdoc` et actuator sont pratiques en dev ; à restreindre en production.
- Les clés JWT éphémères en dev invalident les tokens au redémarrage.
- Le Module 0 chap. 0/1 est livré/testé avec résidus E8 acceptés (voir `SUIVI_AVANCEMENT.md`).
