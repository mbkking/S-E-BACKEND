<!-- Document E8_MATRICE_PERMISSIONS.md du projet S&E. -->
# E8 — Matrice permissions Module 0 (source code/seed)

> **Statut** : BROUILLON pour validation métier/sécurité.
> **Date** : 2026-12-01
> **Sources** : `V12__seed_permissions.sql`, `V13__seed_system_roles.sql`, contrôleurs `@PreAuthorize`, `SUIVI_AVANCEMENT.md`.
> **Règle** : l'autorisation serveur fait foi (`@PreAuthorize` + `AccessPolicy` + deny-by-default). Cette matrice est un support de recette, pas une source d'autorité indépendante.

## 1. Endpoints et permission requise

| Endpoint | Méthode | Permission / condition | Notes |
|---|---:|---|---|
| `/api/v1/auth/login` | POST | Public | Throttling/lockout |
| `/api/v1/auth/refresh` | POST | Public (token refresh valide) | Rotation/révocation |
| `/api/v1/auth/logout` | POST | Authentifié | Révocation session/token |
| `/api/v1/auth/me` | GET | Authentifié | Profil courant |
| `/api/v1/auth/forgot-password` | POST | Public | Réponse neutre |
| `/api/v1/auth/reset-password` | POST | Public (token valide) | Usage unique |
| `/api/v1/auth/change-password` | POST | Authentifié | Révocation autres sessions |
| `/api/v1/users` | GET | `user:read` | Périmètre B-12 |
| `/api/v1/users` | POST | `user:create` | MDP temporaire B-04 |
| `/api/v1/users/{id}` | GET | `user:read` | 404 hors périmètre |
| `/api/v1/users/{id}` | PATCH | `user:update` | `active` dans body → 400 |
| `/api/v1/users/{id}/activate` | POST | `user:activate` | Audit |
| `/api/v1/users/{id}/deactivate` | POST | `user:deactivate` | Révoque sessions, pas suppression physique |
| `/api/v1/users/{id}/unlock` | POST | `user:unlock` | Audit |
| `/api/v1/users/{id}/roles` | POST | `user:assign_role` | B-10 dernier admin → 409 |
| `/api/v1/users/{id}/roles/{assignmentId}` | DELETE | `user:revoke_role` | B-10 dernier admin → 409 |
| `/api/v1/roles` | GET | `role:read` | — |
| `/api/v1/roles` | POST | `role:create` | — |
| `/api/v1/roles/{id}` | GET | `role:read` | — |
| `/api/v1/roles/{id}` | PATCH | `role:update` | Rôle système protégé B-07 |
| `/api/v1/roles/{id}/permissions` | PUT | `role:update` | Bump authz_version N-06 |
| `/api/v1/permissions` | GET | `role:read` ou `role:update` (selon contrôleur) | À confirmer exactitude avec code |
| `/api/v1/audit` | GET | `audit:read` | Read-only |
| `/api/v1/audit/{eventId}` | GET | `audit:read` | 404 inconnu |
| `/api/v1/referentials/**` GET | GET | `reference:read` | Lecture seule |

## 2. Rôles système (V13) — résumé

| Rôle | Portée prévue | Points d'attention |
|---|---|---|
| ADMIN | Administration socle technique | Pas d'accès métier nominatif par défaut ; valider séparation devoirs |
| DIR | Direction/pilotage | `reference:read`, `project:read_metadata` |
| COORD, CP, SE, SUP, AGENT, FIN | Opérationnels | `reference:read` inclus (V13) ; valider moindre privilège métier |
| BAIL | Bailleur | `reference:read` inclus par V13 actuel ; `project:read_metadata` non accordé tant que partage non défini (note V13) — **À VALIDER** |

## 3. Contrôles à valider métier/sécurité

- [ ] Confirmer que chaque endpoint a la permission attendue par la politique métier.
- [ ] Confirmer que BAIL doit avoir `reference:read` (V13 l'accorde) ; arbitrer avec "pas de project:read_metadata tant que partage non défini".
- [ ] Confirmer périmètre lecture audit : global plateforme ou restreint organisation/périmètre.
- [ ] Confirmer séparation ADMIN technique vs accès données métier nominatives.
- [ ] Vérifier qu'aucun endpoint sensible n'est accessible avec simple authentification sans permission.
- [ ] Exporter snapshot OpenAPI et joindre à la recette.
