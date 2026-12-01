<!-- Document ADR-0011-securite-openapi-par-operation.md du projet S&E. -->
# ADR-0011 — Sécurité OpenAPI déclarée opération par opération

**Statut :** Accepté (validé le 2026-12-01)
**Date :** 2026-12-01
**Sources :** Exigence N-09 (documentation : résumé, paramètres, schémas, codes, permissions, exemples), Catalogue p. 5 (endpoints publics vs authentifiés), `docs/adr/ADR-0006-contrat-api-erreurs.md`.

## Contexte

La documentation OpenAPI doit refléter fidèlement qui peut appeler quoi : les endpoints publics (`login`, `refresh`, `forgot-password`, `reset-password`, `health`) ne demandent aucun jeton, tous les autres exigent le bearer JWT. springdoc offre deux mécanismes : une exigence de sécurité **globale** annulée par `security = {}` côté annotation, ou une exigence posée **opération par opération**.

## Décision

- **Pas de exigence globale** dans le bean `OpenAPI` : aucune liste `security` racine dans le document.
- Un `OpenApiCustomizer` (`bearerSecurityForAuthenticatedOperations`, dans `OpenApiConfig`) parcourt le document généré et :
  - pose `"security": [{"bearerAuth": []}]` sur **toute opération non publique** ;
  - pose une exigence **vide** (`"security": []`, explicite) sur la **liste blanche** des opérations publiques (`health`, `login`, `refresh`, `forgotPassword`, `resetPassword`) ;
  - ne touche jamais une opération qui porte déjà une exigence non vide (les annotations `security = {}` des contrôleurs restent lisibles dans le code).
- Un identifiant d'opération **absent n'est jamais considéré comme public** : un nouvel endpoint est donc **sécurisé dans la documentation par défaut**, et exige une modification explicite de la liste blanche pour être déclaré public.
- Le schéma `bearerAuth` (HTTP, JWT) reste déclaré dans `components.securitySchemes`.
- Un test d'intégration (`AuthOpenApiDocumentationIntegrationTest`) verrouille le contrat : résumés présents sur les 7 endpoints auth, codes documentés (400/401/429/503), exigence vide sur les publics, `bearerAuth` sur les authentifiés.

## Conséquences

- La sécurité documentée ne peut plus « diverger silencieusement » vers du tout-public : le défaut est l'exigence de jeton.
- Le coût est une liste blanche à maintenir dans `OpenApiConfig` ; elle est au même endroit que la configuration OpenAPI et couverte par un test.
- Les annotations `security = {}` sur les contrôleurs publics deviennent partiellement redondantes : elles restent pour la lisibilité du code et l'indépendance vis-à-vis du customizer.

## Alternatives écartées

- **Exigence globale `bearerAuth` + `security = {}`** : springdoc ne restitue pas de façon fiable l'annulation par liste vide au niveau opération ; en cas d'oubli d'annotation, un endpoint public apparaîtrait comme protégé (ou l'inverse selon les versions).
- **Aucune exigence documentée** (ni globale ni locale) : Swagger UI ne saurait plus distinguer un endpoint public d'un endpoint protégé — N-09 exige que la permission/la sécurité soit documentée.
- **Liste blanche par chemin** (`/api/v1/auth/login`) : plus fragile que l'identifiant d'opération (dépend du préfixe de contexte et du `@RequestMapping`).
