# S-E Backend

Backend de la plateforme de **Suivi & Évaluation (S&E)** pour ONG.

## Stack technique

- **Java** 21
- **Spring Boot** 4.2.0 (Web MVC, Security, OAuth2 Resource Server/JWT, Data JPA, Validation, Actuator, Mail)
- **PostgreSQL** ≥ 15 (développement local validé avec PostgreSQL 18.4)
- **Flyway** (migrations SQL versionnées)
- **Maven Wrapper** (`mvnw` / `mvnw.cmd`) inclus
- **OpenAPI/Swagger** via springdoc
- **Tests** : JUnit 5, Mockito, Spring Boot Test, Testcontainers (PostgreSQL), JaCoCo

## Prérequis

Installer les outils suivants avant d’ouvrir le projet :

| Outil | Version recommandée | Notes |
|---|---:|---|
| JDK | 21 | Exemple Windows : `C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot` |
| Git | récent | Pour cloner le dépôt |
| PostgreSQL | ≥ 15 (18.x recommandé) | Base locale pour le profil `local` |
| Docker Desktop | récent | **Requis** pour les tests d’intégration Testcontainers |
| IDE (optionnel) | IntelliJ IDEA / VS Code / Eclipse | Support Java 21 + Maven |

> Maven n’a pas besoin d’être installé globalement : utiliser le wrapper du projet (`mvnw.cmd` sur Windows, `./mvnw` sur Linux/macOS).

## Ouvrir le projet sur un autre disque / autre machine

Le projet peut être placé sur n’importe quel disque ou dossier (ex. `D:\Projets\S-E-BACKEND`, `M:\ONG\S-E-backend`).

1. **Cloner ou copier** le dépôt dans le dossier cible.
2. **Installer le JDK 21** et vérifier `JAVA_HOME`.
3. **Installer PostgreSQL** (version minimale 15 ; 18.x recommandé) et créer une base (par défaut `se`).
4. **Installer Docker Desktop** si vous voulez lancer les tests d’intégration.
5. **Configurer les variables d’environnement** (voir ci-dessous) si votre DB/port/mot de passe diffère.
6. Ouvrir un terminal **dans la racine du projet** (le dossier qui contient `pom.xml` et `mvnw.cmd`).

### Vérification rapide

```powershell
# Windows PowerShell
java -version
docker --version
.\mvnw.cmd -v
```

```bash
# Linux / macOS
java -version
docker --version
./mvnw -v
```

## Configuration

La configuration principale est dans `src/main/resources/application.yml`. Le profil par défaut est `local`.

### Variables d’environnement utiles

| Variable | Défaut | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/se` | URL JDBC PostgreSQL |
| `DB_USERNAME` | `postgres` | Utilisateur DB |
| `DB_PASSWORD` | `mouba12345` | Mot de passe DB (valeur dev locale — **à changer** hors dev) |
| `SERVER_PORT` | `8080` | Port HTTP |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` | Origines CORS autorisées |
| `JWT_ISSUER` | `https://api.se.ong` | Issuer JWT |
| `JWT_AUDIENCE` | `se-backend` | Audience JWT |
| `JWT_PRIVATE_KEY` | vide | Clé privée JWT (sinon paire éphémère en dev/test) |
| `JWT_PUBLIC_KEY` | vide | Clé publique JWT |
| `BOOTSTRAP_ENABLED` | `false` | Bootstrap admin initial |
| `MAIL_ENABLED` | `false` | Envoi mail |

> `src/main/resources/application-local.yml` contient des valeurs de développement locales. Pour un autre environnement, privilégier les variables d’environnement ou un profil dédié sans secrets commités.

## Base de données locale

1. Créer la base PostgreSQL :

```sql
CREATE DATABASE se;
```

2. Vérifier les identifiants dans `application-local.yml` ou exporter les variables :

```powershell
$env:DB_URL="jdbc:postgresql://localhost:5432/se"
$env:DB_USERNAME="postgres"
$env:DB_PASSWORD="votre_mot_de_passe"
```

3. Au démarrage, **Flyway** applique automatiquement les migrations `src/main/resources/db/migration`.

## Lancer l’application

Depuis la racine du projet :

```powershell
# Windows
$env:JAVA_HOME="C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot"
.\mvnw.cmd spring-boot:run
```

```bash
# Linux / macOS
export JAVA_HOME=/chemin/vers/jdk-21
./mvnw spring-boot:run
```

L’API démarre par défaut sur `http://localhost:8080`.

## Endpoints utiles

- Swagger UI : `http://localhost:8080/swagger-ui.html`
- OpenAPI : `http://localhost:8080/v3/api-docs`
- Health : `http://localhost:8080/actuator/health`

## Tests

Les tests d’intégration utilisent **Testcontainers** : Docker doit être démarré.

```powershell
# Compilation sans tests
.\mvnw.cmd -DskipTests compile

# Tous les tests
.\mvnw.cmd test

# Un test ciblé
.\mvnw.cmd "-Dtest=CollectionIntegrationTest" test

# Vérification + couverture JaCoCo
.\mvnw.cmd verify
```

## Structure du projet

```text
.
├── docs/                    # ADR, cadrage, recette, OpenAPI exporté
├── src/main/java/com/ong/se/
│   ├── audit/               # Journal d'audit (consultation)
│   ├── beneficiary/         # M8 Bénéficiaires, ménages, interventions ; effacement A1.7
│   ├── collection/          # M4 Formulaires, soumissions, sync
│   ├── common/              # Erreurs, sécurité, API, web
│   ├── dashboard/           # M6 Tableaux de bord et analyses
│   ├── document/            # M10 Gestion documentaire
│   ├── evaluation/          # M7 Évaluations et recommandations
│   ├── execution/           # M5 Suivi d'exécution et actions correctives
│   ├── health/              # Santé du service
│   ├── identity/            # Auth, users, rôles, MFA
│   ├── indicator/           # M3 Indicateurs, cibles, réalisations
│   ├── logframe/            # M2 Cadre logique
│   ├── organization/        # Organisation
│   ├── project/             # M1 Projets/programmes, structure, partages (A1.2)
│   ├── reference/           # Référentiels géographiques
│   ├── risk/                # M9 Risques et mesures d'atténuation
│   └── transversal/         # M11 Paramètres, rapports, imports/exports, notifications
├── src/main/resources/
│   ├── application*.yml
│   └── db/migration/        # Migrations Flyway V1..V63
├── src/test/java/           # Tests unitaires/intégration
├── SUIVI_AVANCEMENT.md      # Suivi des modules/lots
└── pom.xml
```

## Modules livrés

Le suivi détaillé est dans [`SUIVI_AVANCEMENT.md`](./SUIVI_AVANCEMENT.md).

| Module | Statut |
|---|---|
| M0 — Socle transverse | TESTÉ (résidus E8 acceptés) |
| M1 — Projets et programmes | TESTÉ |
| M2 — Cadre logique / théorie du changement | TESTÉ |
| M3 — Indicateurs, cibles, réalisations | TESTÉ |
| M4 — Formulaires, collecte, workflow, sync offline | TESTÉ (MVP) |
| M5 — Suivi d'exécution et actions correctives | TESTÉ |
| M6 — Tableaux de bord et analyses | TERMINÉ |
| M7 — Évaluations et recommandations | TERMINÉ |
| M8 — Bénéficiaires, ménages, interventions | TERMINÉ |
| M9 — Risques et mesures d'atténuation | TESTÉ |
| M10 — Gestion documentaire | TESTÉ |
| M11 — Services transversaux (paramètres, rapports, imports/exports) | TESTÉ |

## Dépannage

- **`JAVA_HOME` non défini** : pointer vers un JDK 21 valide avant de lancer Maven.
- **Erreur DB/Flyway** : vérifier `DB_URL`, utilisateur/mot de passe, et que PostgreSQL tourne. En dev, si des migrations historiques ont été modifiées, une base déjà migrée peut nécessiter `flyway:repair`.
- **Tests Testcontainers échouent** : vérifier que Docker Desktop est démarré et accessible.
- **Port 8080 occupé** : définir `SERVER_PORT`.
- **Push GitHub échoue** : authentifier avec `gh auth login`, un PAT HTTPS, ou une clé SSH.
