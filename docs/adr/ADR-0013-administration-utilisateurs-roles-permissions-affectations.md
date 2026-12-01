<!-- Document ADR-0013-administration-utilisateurs-roles-permissions-affectations.md du projet S&E. -->
# ADR-0013 — Administration des utilisateurs, rôles, permissions et affectations (E6)

**Statut :** Accepté (validé le 2026-12-01)
**Date :** 2026-12-01
**Sources :** NFR-SEC-02 (RBAC + périmètre, refus par défaut), Catalogue p. 4 §0.3, p. 5 et p. 41 ; Cahier p. 3 ; cadrage §2.3 (U-01 à U-13), §5.2, §5.4 (N-06) ; ADR-0008 (B-13), ADR-0005 (B-04), ADR-0012 (B-12) ; B-07, B-08, B-10, N-08, N-09.

## Contexte

E6 met en production les quinze endpoints d'administration prévus au contrat (§6) : `GET/POST /users`, `GET/PATCH /users/{userId}`, `POST /users/{userId}/activate`, `POST /users/{userId}/deactivate`, `POST /users/{userId}/unlock`, `POST /users/{userId}/roles`, `DELETE /users/{userId}/roles/{assignmentId}`, `GET/POST /roles`, `GET/PATCH /roles/{roleId}`, `PUT /roles/{roleId}/permissions` et `GET /permissions`.

Aucun mécanisme nouveau n'est inventé : la chaîne d'autorisation (ports `PermissionEvaluator`/`ScopeGuard` dans `common.security`, implémentations dans `identity.application`), le cache versionné `authz_version`, la révocation de session et l'audit de E5/E4 sont réutilisés tels quels. Les invariants B-07 (catalogue), B-08 (statut via commandes dédiées) et B-10 (dernier administrateur) deviennent opérationnels.

## Décision

### 1. Une responsabilité applicative par flux

- `UserAdministrationService` (liste, création, fiche, profil, cycle de vie), `RoleAssignmentService` (affecter/retraiter), `RoleAdministrationService` (rôles, permissions) et `PermissionCatalogService` (catalogue) — un service par flux, les contrôleurs (E6 : `UserAdministrationController`, `RoleController`, `PermissionController`) restant des adaptateurs web.

### 2. Création de compte (B-04)

- `POST /users` ne transporte **aucun** mot de passe : le serveur génère un temporaire (20 caractères, alphabet sans ambiguïtés, `SecureRandom`), le renvoie **une seule fois** en 201 (`temporaryPassword`), impose `must_change_password=true`, enregistre `created_by` = acteur et valide la politique N-01 (`passwordPolicy.validate`).
- Le mot de passe temporaire n'apparaît ni dans la requête, ni dans l'audit (`afterData` = champs uniquement) ni dans les logs.

### 3. Modification de profil (B-08)

- `PATCH /users/{userId}` accepte uniquement `firstName`, `lastName`, `phone`, `email` : un champ absent signifie « inchangé », au moins un champ requis.
- `active` présent dans le corps est **refusé** (400 `VALIDATION_ERROR`, champ `active`) au profit des commandes dédiées `activate`/`deactivate` ; tout champ inconnu est rejeté (400) via `@JsonAnySetter`.
- `If-Match` optionnel sur la version : version obsolète ⇒ 409 `CONFLICT`.

### 4. Cycle de vie des comptes

- `activate`, `deactivate`, `unlock` sont **idempotents** (200 systématique, audité systématiquement) ; seules les transitions effectives incrémentent `authz_version` (N-06).
- `deactivate` révoque toutes les sessions et refresh tokens (raison `ACCOUNT_DEACTIVATED`) puis invalide les droits via bump ; `unlock` efface le verrou et le compteur d'échecs.

### 5. Rôles et permissions (B-07)

- Rôles système protégés : `PATCH /roles/{roleId}` et `PUT /roles/{roleId}/permissions` ⇒ 409 `ConflictException` (« Rôle système protégé : modification non autorisée. »).
- Code de rôle normalisé en majuscules, unicité ⇒ 409 ; libellé/description modifiés sans effet sur les droits (pas de bump `authz_version`).
- `PUT /roles/{roleId}/permissions` : remplacement **atomique** (liste vide acceptée, codes trimmés, inconnu ⇒ 400 avec `fieldErrors` champ `permissionCodes`).

### 6. Affectations et périmètre (ADR-0003 / ADR-0012 / B-12)

- `POST /users/{userId}/roles` crée une affectation contextualisée (organisation, projet éventuel, zone à un seul niveau) validée par `ScopeGuard` ; l'organisation de l'affectation dérive de celle de la cible si absente.
- Une affectation organisationnelle large (sans zone) est acceptée comme périmètre organisationnel ; elle ne couvre, par construction, **aucune zone** (arbitré en ADR-0012, confirmé À VALIDER en E6 — §9).

### 7. Invariant dernier administrateur (B-10)

- Trois opérations protégées : retrait d'affectation, remplacement de permissions, désactivation.
- Refus : 409 + audit `FAILURE` (`LAST_ROLE_ADMINISTRATOR`, détail fixe) via `AuditService.recordIsolatedFailure` (`REQUIRES_NEW`) pour survivre au rollback de la transaction d'application.
- Exception à l'invariant : un autre porteur actif conserve le droit (cas « autorisé »).

### 8. Catalogue des permissions (U-08, B-07)

- `GET /permissions` : regroupement par ressource (ordre croissant), catalogue seedé (23 permissions, 10 ressources) ; lecture seule, non paginée (le catalogue n'accepte pas de paramètres de pagination) ; droit `permission:read` requis (403 sans, 401 sans jeton).

### 9. Suppression (N-08)

- Aucun `DELETE` utilisateur ni rôle n'existe ; seuls les retraits d'affectation (`DELETE /users/{userId}/roles/{assignmentId}`) suppriment physiquement la ligne, avec audit de la suppression.

### 10. Documentation OpenAPI (N-09)

- Les 15 opérations sont documentées (`@Operation` résumé/description, codes de réponse 200/201/400/401/403/404/409, paramètres `q/status/roleId/page/size/sort` sur `GET /users`, exemples `@ExampleObject`) ; sécurité `bearerAuth` posée par défaut par `OpenApiCustomizer`, aucune opération administrative publique.

## Conséquences

- Tous les endpoints d'administration héritent de la chaîne E5 : refus par défaut (401/403/404), cache `authz_version`, invalidation à chaque écriture de droits.
- L'audit porte désormais sur les actions d'administration (création, profil, affectation, rôles, permissions, cycle de vie) avec minimisation (listes de champs, codes/UUID, aucun secret ni PII).
- L'invariant B-10 ajoute une lecture de comptes actifs avant toute opération sensible, et une écriture d'audit isolée (`REQUIRES_NEW`) avant le refus.
- Les catalogues d'administration ne sont pas paginés : la taille du catalogue (10 ressources) reste maîtrisée, mais toute évolution future devra prévoir un contrat.

## Alternatives écartées

- **Statut modifiable via `PATCH /users`** : rejeté (B-08) au profit des commandes dédiées — un PATCH de profil ne doit pas altérer l'accès.
- **Soft delete / archivage des utilisateurs et rôles** : rejeté (N-08) — pas de suppression physique des comptes/rôles ; seules les affectations sont supprimables.
- **Pagination des catalogues** : rejetée pour `GET /permissions` (U-08) — ressource de référence fixe.
- **Mot de passe temporaire renvoyé au client lors de la création** : rejetée (B-04) — le serveur génère, n'expose qu'une fois et impose le changement.

## Points à confirmer (À VALIDER)

1. **Portée de l'invariant B-10** : comptage global des porteurs actifs (décision actée) ou par organisation ?
2. **Affectation organisationnelle large** : hors périmètre de zone — confirmée comme limite connue, à trancher si le métier veut un périmètre zone « organisation ».
3. **Jetons après révocation** : access tokens restant valides ≤ TTL après logout/révocation — **À VALIDER** côté client (risque ouvert, §9).
