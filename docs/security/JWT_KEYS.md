<!-- Document JWT_KEYS.md du projet S&E. -->
# Clés JWT RS256 — génération, stockage et rotation

**Périmètre :** Module 0 — Socle, E3 (B-06, ADR-0004).
**Règle absolue :** les clés vivent **hors du dépôt**. Aucun `.pem`, aucun secret n'est committé (`.gitignore` : `*.pem`, `secrets/`, `.env`).

## 1. Génération

```bash
# Clé privée (PKCS#8) — 2048 bits minimum
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:2048 -out jwt_private.pem

# Clé publique (X.509) dérivée
openssl pkey -in jwt_private.pem -pubout -out jwt_public.pem
```

`jwt_private.pem` commence par `-----BEGIN PRIVATE KEY-----` (PKCS#8) ; une clé au format `RSA PRIVATE KEY` (PKCS#1) doit être convertie :

```bash
openssl pkcs8 -topk8 -nocrypt -in jwt_rsa.pem -out jwt_private.pem
```

Ne **jamais** afficher, journaliser ou coller le contenu de `jwt_private.pem`.

## 2. Configuration

Deux modes, tous deux lus par `JwtKeyLoader` (`app.security.jwt.*`) :

| Variable | Rôle |
|---|---|
| `JWT_PRIVATE_KEY` | chemin d'un fichier monté **ou** PEM inline |
| `JWT_PUBLIC_KEY` | chemin d'un fichier monté **ou** PEM inline |
| `JWT_KEY_ID` | `kid` inscrit dans l'en-tête des jetons (défaut `se-1`) |
| `JWT_ISSUER` / `JWT_AUDIENCE` | `iss` / `aud` contrôlés à chaque validation |
| `JWT_ACCESS_TOKEN_TTL` | durée de vie (défaut `PT15M`) |

Comportement de chargement :

1. **Les deux clés fournies** (fichier ou inline) → paire utilisée telle quelle.
2. **Aucune clé** → paire éphémère générée au démarrage avec un **avertissement** en log. Valide en développement et en test, **interdit en production** : avec le profil `prod`, l'application refuse de démarrer (`IllegalStateException`).
3. **Une seule clé fournie** → refus explicite (jamais de démarrage avec une paire incohérente).
4. **Fichier introuvable** → message d'erreur indiquant le chemin, sans jamais reproduire le contenu de la clé.

Exemple (ocker/compose, clés montées en `secrets` déclarés hors dépôt) :

```yaml
environment:
  JWT_PRIVATE_KEY: /run/secrets/jwt_private.pem
  JWT_PUBLIC_KEY: /run/secrets/jwt_public.pem
  JWT_KEY_ID: se-1
```

## 3. Rotation

Le `kid` permet de faire cohabiter deux paires pendant la transition :

1. Générer la nouvelle paire (`se-2`), la monter aux côtés de l'ancienne.
2. Basculer `JWT_KEY_ID` sur `se-2` **après** publication de la clé publique `se-2` auprès des services validateurs.
3. Conserver `se-1` (publique) tant que des access tokens `se-1` sont encore vivants (au maximum `JWT_ACCESS_TOKEN_TTL`, soit 15 min + marge de `clock-skew`).
4. Retirer l'ancienne clé privée.

**Révocation d'urgence** (fuite de la clé privée) : la rotation seule ne révoque pas les access tokens déjà émis ; il faut en plus révoquer les sessions (`auth_sessions.revoked_at`) et les refresh tokens concernés. Ce scénario est tracé en audit.

## 4. Interdits

- Committé, taggué ou versionné sous quelque forme que ce soit.
- Imprimé dans un log, une trace d'erreur, un rapport de test ou un dump.
- Réutilisé d'un environnement à l'autre (une paire par environnement).
- Remplacé par un secret partagé (`HS256`) : l'ADR-0004 l'écarte explicitement.
