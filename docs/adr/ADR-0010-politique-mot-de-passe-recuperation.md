<!-- Document ADR-0010-politique-mot-de-passe-recuperation.md du projet S&E. -->
# ADR-0010 — Politique de mot de passe et récupération hors bande

**Statut :** Accepté (validé le 2026-12-01)
**Date :** 2026-12-01
**Sources :** Cahier NFR-SEC-01/02/03 (N-01, N-02, N-03), Catalogue p. 5 (A-04, A-05, A-06), `docs/cadrage/MODULE_0_CADRAGE.md` §5.4, B-04 (mot de passe temporaire).

## Contexte

L'étape E4 apporte le cycle de vie complet du mot de passe : politique de création (N-01), récupération par jeton (A-04/A-05), changement (A-06) et révocation de sessions (N-03). Trois points structurels doivent être tranchés : la source de vérité pour la détection des mots de passe compromis, le canal de livraison du jeton de réinitialisation, et la sémantique exacte de la révocation des sessions.

## Décision

### 1. Politique de mot de passe (N-01)

- **12 caractères minimum**, **200 caractères maximum**, **aucune règle de composition artificielle** (pas de majuscule/minuscule/chiffre/symbole imposé) — conforme à N-01 et aux recommandations modernes (NIST SP 800-63B).
- **Déni-liste de mots de passe compromis embarquée** dans `classpath:security/password-denylist.txt`, chargée une fois au démarrage, comparaison **insensible à la casse et tronquée à 128 caractères** (Born rule).
- Violations renvoyées en **400 `VALIDATION_ERROR`** avec `fieldErrors[i].code` (`PASSWORD_TOO_SHORT`, `PASSWORD_TOO_LONG`, `PASSWORD_COMPROMISED`) ; le mot de passe apparaît **jamais** dans le message.
- Vérification **avant toute écriture** : un mot de passe non conforme n'est ni haché ni persisté, et la politique n'est pas auditable (erreur de contrat, pas d'événement de sécurité — les vrais échecs eux le sont).

### 2. Livraison du jeton de récupération (A-04)

- **Port applicatif** `PasswordResetMailer` (interface du domaine) avec une implémentation SMTP `SmtpPasswordResetMailer` branchée sur la configuration `app.mail.*` (variables d'environnement, jamais de secret en base ni en journal).
- **Sans canal configuré → `503 SERVICE_UNAVAILABLE` avant toute lecture de base** : la réponse est strictement identique pour un compte connu et un compte inconnu (aucun oracle d'énumération, aucun jeton créé, aucune écriture audit).
- **Réponse neutre 200** (`data` absent) pour toute demande avec canal actif, connue ou non du système.
- Jeton : 32 octets aléatoires encodés en base64url, **persistés uniquement hachés (SHA-256)**, durée de vie **30 minutes** (N-02), **usage unique** (`used_at`), expiration portée par `CHECK (expires_at > created_at)` (V8).
- **Échec d'envoi** : la réponse reste 200 neutre, l'événement est audité en échec (`MAIL_SEND_FAILED`) — on ne révèle pas à l'attaquant que l'adresse existe.

### 3. Révocation de sessions (N-03)

- **Changement de mot de passe** : toutes les sessions sont révoquées **sauf la session courante** (l'utilisateur ne se retrouve pas déconnecté de l'opération qui vient de réussir) ; ses autres refresh tokens sont révoqués avec les sessions.
- **Réinitialisation par jeton** (compte non accessible) : **toutes** les sessions et tous les refresh tokens sont révoqués, l'adresse IP courante ne permettant pas d'identifier « la » session légitime.
- La réinitialisation remet aussi `must_change_password = 0` et remet `failed_login_attempts` à zéro ; le changement remet `must_change_password` (B-04) et `password_changed_at`.

## Conséquences

- La déni-liste embarquée est **statique** : elle couvre les mots de passe les plus répandus mais pas les fuites récentes. Une vérification en ligne (Have I Been Pwned, API k-anonymat) est laissée comme **point ouvert pour E8** (nécessite un choix réseau et un ADR de révision).
- Le SMTP est une **dépendance d'exploitation** : sans configuration, la récupération est indisponible (503 explicite) — comportement voulu et testé (`ForgotPasswordMailDisabledIntegrationTest`).
- Les tests utilisent un faux transport en mémoire (`@Primary`) : le jeton de test n'existe nulle part hors JVM, jamais dans un journal.

## Alternatives écartées

- **Vérification HIBP en ligne dès E4** : dépendance réseau dans le chemin de création de mot de passe, latence et politique de données à arbitrer (l'hachage partiel sort du socle) → report E8.
- **Jeton de réinitialisation en clair en base** : interdit (« aucun secret en base ») ; le hachage SHA-256 suffit pour un jeton de 32 octets aléatoires.
- **Réponse 404/400 pour un compte inconnu à A-04** : brise la neutralité et crée un oracle d'énumération d'utilisateurs.
- **Déconnecter l'utilisateur courant lors d'un changement de mot de passe** : désagréable et non requis par N-03, qui demande de révoquer les *autres* sessions.

## Points à confirmer (À VALIDER)

1. **Déni-liste locale vs HIBP** : couverture acceptable pour le Module 0 ? (décision de report E8 actée côté lot)
2. **Invalidation des jetons de reset précédents** : une nouvelle demande de récupération marque les jetons non utilisés précédents comme utilisés — hypothèse de sécurité raisonnable mais non explicitement prescrite par le catalogue.
3. **Livraison par email uniquement** : aucun canal SMS/téléphone n'est prescrit ; à confirmer avec l'exploitation.
