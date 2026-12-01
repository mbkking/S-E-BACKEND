<!-- Document ADR-0004-jetons-et-sessions.md du projet S&E. -->
# ADR-0004 — JWT RS256 court + refresh token opaque rotatif

**Statut :** Accepté (validé le 2026-11-30 — décisions B-05, B-06, N-02, N-03, N-05)
**Date :** 2026-11-30
**Sources :** Catalogue p. 5, p. 7 et p. 40 ; Cahier NFR-SEC-01/03 p. 8–9.

## Contexte

Il faut un access token court, validable sans appel base à chaque requête, et un refresh token révocable et rotatif. Le catalogue impose la validation de l'algorithme, de l'émetteur, de l'audience et de l'expiration. Aucune politique de transport (cookie vs body) n'est fixée.

## Décision

- **Access token JWT RS256**, clé privée hors dépôt, clé publique distribuée, `kid` pour la rotation. Claims minimaux : `sub`, `sid`, `authz_version`, `iss`, `aud`, `iat`, `exp`.
- **Refresh token opaque** de 256 bits, stocké **haché en SHA-256** (unique, recherche O(1)), avec `family_id` et rotation à usage unique.
- Réutilisation d'un refresh déjà consommé ⇒ révocation de toute la famille + audit `AUTH_REFRESH_REUSE_DETECTED`.
- **Transport API-first** : access token en mémoire côté client, refresh token dans le corps JSON ; pas de cookie, donc CSRF désactivé avec justification documentée. `SameSite`/CSRF à revoir si un cookie est introduit plus tard.
- Durées configurables : access 15 min, refresh 30 jours glissants, reset 30 min.
- Une session (`auth_sessions`) regroupe les refresh tokens d'un contexte/appareil ; logout et désactivation révoquent les sessions concernées.

## Conséquences

- Révocation effective et détection de vol ; pas de secret réversible en base.
- Gestion de clés et rotation à documenter ; en cas de fuite de clé privée, rotation + invalidation.
- Refresh token exposé au JavaScript : risque XSS à mitiger (CSP, échappement, revue front).

## Alternatives écartées

- HS256 : secret partagé, rotation et découplage futur plus difficiles.
- Cookie `HttpOnly` + CSRF : plus sûr contre XSS mais impose un flux cookie/CSRF que le catalogue ne décrit pas ; à reconsidérer si le front l'exige.
- Refresh JWT : révocation immédiate impossible sans état.
