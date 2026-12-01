<!-- Document ADR-0009-rate-limiting-en-memoire.md du projet S&E. -->
# ADR-0009 — Rate limiting d'authentification en mémoire

**Statut :** Accepté (validé le 2026-12-01)
**Date :** 2026-12-01
**Sources :** Cahier NFR-SEC-03 (A-10 : limitation des tentatives « en mémoire ou via Redis »), Catalogue p. 5 (429), `docs/cadrage/MODULE_0_CADRAGE.md` §5.4 (N-02, N-05).

## Contexte

Le catalogue et le cadrage imposent de limiter le nombre de tentatives de connexion et de rafraîchissement, avec une réponse 429. A-10 admet explicitement une implémentation **en mémoire** ou via Redis. Le socle doit rester déployable en une instance sans dépendance externe supplémentaire, tout en préparant une montée en charge horizontale.

## Décision

- **Limiteur en mémoire** (`InMemoryRateLimiter`) à fenêtre glissante, portée par une clé :
  - `login` : `sha256(email) | IP` — 10 tentatives / 5 min ;
  - `refresh` : `sha256(refreshToken) | IP` — 30 tentatives / 5 min.
- Seuils et fenêtres sont **configurables** (`app.auth.login.*`, `app.auth.refresh.*`) sans redéploiement de code.
- Le contrôle est effectué **avant** toute lecture de base : une attaque par force brute ne génère aucune écriture (pas de `login_attempts`, pas d'audit) au-delà du seuil.
- Un dépassement renvoie `429 TOO_MANY_REQUESTS` (enveloppe RFC 9457, code `TOO_MANY_REQUESTS`) et est tracé en **journal WARN** côté serveur, sans écriture en base afin d'éviter l'amplification d'écritures audit sur un pic d'attaques.

## Conséquences

- **Instance unique** : le compteur est exact et suffisant.
- **Multi-instances** : le budget est **divisé par instance** (10 tentatives par serveur et non par cluster) — limitation assumée, à documenter dans le plan de déploiement.
- **Redémarrage** : les compteurs repartent à zéro, ce qui n'est pas une faille (le verrouillage de compte `A-11` reste en base).
- La fenêtre glissante exacte n'est pas retenue : un compteur par fenêtre glissante approximative par tranches suffit au niveau de risque visé.

## Alternatives écartées

- **Redis** : plus juste en multi-instances mais ajoute une dépendance d'infrastructure avant toute preuve de charge ; A-10 l'autorise comme option ultérieure. À reconsidérer dès le passage à plusieurs instances (nouvel ADR).
- **Rate limiting en base** (table de comptage) : écritures massives sur un pic d'attaque, contention sur `login_attempts`.
- **Bucket token par IP seule** : insuffisant (une même IP peut viser plusieurs comptes) et trop strict derrière un proxy (plusieurs utilisateurs partagent une IP) ; d'où la clé combinée identifiant + IP.

## Point à confirmer (À VALIDER)

Le 429 n'est **pas** écrit dans `login_attempts` ni dans `audit_events` : seule la journalisation WARN en garde la trace. À confirmer en revue sécurité si un archivage des 429 est requis (alors agrégation hors pic).
