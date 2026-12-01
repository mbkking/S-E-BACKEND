<!-- Document ADR-0012-autorisation-permissions-perimetres.md du projet S&E. -->
# ADR-0012 — Autorisation : permissions en autorités, cache versionné et périmètres

**Statut :** Accepté (validé le 2026-12-01)
**Date :** 2026-12-01
**Sources :** NFR-SEC-02 (RBAC + périmètre à chaque requête, refus par défaut), Catalogue p. 4 §0.3, p. 5 et p. 41 ; Cahier p. 3 ; cadrage §2.3 (U-09, U-10), §5.2, §5.4 (N-06) ; `docs/adr/ADR-0003-modele-perimetres.md` (B-01, B-02, B-03, B-09) ; B-12 (403/404).

## Contexte

E5 apporte l'autorisation serveur effective : à chaque requête, le serveur doit vérifier le droit (permission) **et** le périmètre (organisation/projet/zone) de l'utilisateur, refuser par défaut, et ne jamais révéler l'existence d'une ressource hors périmètre. Le JWT porte déjà `authz_version` (N-06) mais les permissions ne sont pas dans le jeton : elles doivent être chargées côté serveur avec un cache court. Aucun endpoint métier n'existe encore (E6) : le mécanisme doit être éprouvé sans en inventer un.

## Décision

### 1. Ports dans `common.security`, implémentations dans `identity`

- `PermissionEvaluator` et `ScopeGuard` (interfaces), `AuthorizationSnapshot` et `ZoneScope` (types de valeur) sont placés dans `com.ong.se.common.security`, conformément à l'arborescence validée du cadrage §5.2.
- Leurs implémentations (`UserAuthorizationService`, `PerimeterScopeGuard`) vivent dans `com.ong.se.identity.application` : le package-by-feature reste maître des données d'identité ; `common.security` ne dépend jamais de `identity`.

### 2. Permissions = autorités Spring Security

- Le filtre JWT calcule l'instantané (version + permissions) et pose les codes de permission comme `GrantedAuthority` : `@PreAuthorize("hasAuthority('audit:read')")` devient la façon naturelle de protéger les futurs endpoints (E6/E7).
- **Refus par défaut** à trois niveaux : compte inconnu/inactif ou `authz_version` périmé ⇒ requête **non authentifiée (401)** ; permission absente ⇒ **403** ; périmètre non couvert ⇒ **404**.

### 3. Cache d'autorisations versionné (N-06)

- `UserAuthorizationService` met en cache l'instantané par utilisateur avec un TTL court `app.auth.authz-cache-ttl` (30 s par défaut, borné à 10 000 entrées avec purge).
- Le filtre compare la version du jeton à la version courante : **écart ⇒ 401** (l'utilisateur se reconnecte ou rafraîchit son jeton, qui émet la version courante).
- **Contrat** : toute écriture d'incrément `authz_version` (affectation, permission, activation/désactivation) doit appeler `PermissionEvaluator.invalidate(userId)` — le TTL ne couvre que les écritures oublieuses.

### 4. Contrôle de périmètre (`ScopeGuard`)

- **Organisation** : l'affectation doit nommer l'organisation cible.
- **Projet** : une affectation bornée à un projet couvre ce projet ; une affectation organisation large (sans projet) couvre les projets de son organisation.
- **Zone** : couverture hiérarchique le long de `regions → departments → communes → villages` (affectation région ⇒ tout le dessous ; commune ⇒ ses villages ; à niveau égal, égalité stricte).
- Toute cible non couverte **ou inexistante** ⇒ même `404 NOT_FOUND` « Ressource introuvable. » (B-12 : le 403 reste réservé au droit manquant sur une ressource connue).

### 5. Aucun endpoint métier inventé — sonde de test uniquement

L'autorisation est éprouvée par `AuthorizationProbeController`, **fixture des sources de test** (jamais empaquetée dans le jar livré) : `@PreAuthorize` sur `/api/v1/_probe/permission` (401/403/200) et `ScopeGuard` sur `/api/v1/_probe/organization/{id}` (200/404 identique à l'inconnu). Les endpoints métier d'E6 réutiliseront exactement ces mécanismes.

## Conséquences

- Chaque requête authentifiée coûte au pire une lecture de cache (TTL 30 s) et, au premier passage, une requête SQL d'affectations/permissions.
- Un changement de rôle « déconnecte » sémantiquement les vieux jetons : le rafraîchissement (déjà livré en E3) suffit à récupérer, sans nouveau login.
- Les règles de couverture projet/zone sont des **hypothèses structurantes** (ADR-0003 les avait explicitement laissées à confirmer) : elles sont isolées dans `PerimeterScopeGuard` et testées, une évolution ne touche que cette classe.
- La sonde de test ajoute un contexte Spring dédié à la classe d'autorisation (légèrement plus lent).

## Alternatives écartées

- **Permissions dans le JWT** : simple mais périmées jusqu'à 15 min sans interruption possible ; N-06 impose un chargement serveur avec cache court.
- **`hasPermission(#id,'type','read')`** (SPEL d'autorisation métier de Spring) : nécessite un mapping type→entité qui n'existe pas encore (aucune ressource métier) — reporté à l'usage réel.
- **Vérifier le périmètre dans le filtre HTTP uniquement** : le périmètre dépend de la ressource ciblée, inconnue avant le contrôleur ; le `ScopeGuard` en service applicatif est le seul endroit possible.
- **403 pour hors périmètre** : briserait B-12 (laissé au choix et tranché « 404 masqué ») et créerait un oracle d'énumération.

## Points à confirmer (À VALIDER)

1. **Couverture du projet** : l'affectation organisation large couvre-t-elle tous les projets de l'organisation ? (choix : oui)
2. **Couverture de zone** : un affectation commune couvre-t-elle ses villages et un affectation région tout son ensemble ? (choix : oui, couverture hiérarchique — « zone = nœud ou ensemble » restait ouvert en ADR-0003)
3. **401 sur jeton à `authz_version` périmé** (plutôt que 403 avec permissions vides) : confirmer que la récupération par refresh est acceptable côté client.
