<!-- Document ADR-0014-consultation-journal-audit.md du projet S&E. -->
# ADR-0014 — Consultation du journal d'audit (E7)

**Statut :** Accepté (validé le 2026-12-01)
**Date :** 2026-12-01
**Sources :** ADR-0007 (journal append-only, D-01 à D-05, N-04) ; NFR-AUD-01 ; RG-30 ; Catalogue p. 4 §0.3, p. 7 et p. 40 §14.2 ; Cahier p. 10–12 ; cadrage §2.3 (E7), §5.1 (audit) ; N-09.

## Contexte

E2 a livré la table `audit_events`, le trigger append-only (V11) et le service d'écriture `AuditService` (propagation `MANDATORY`/`REQUIRES_NEW`). E3–E6 ont produit les événements d'authentification et d'administration. E7 expose la consultation en lecture seule, conformément à ADR-0007 (« Consultation via `GET /audit` et `GET /audit/{eventId}`… »).

## Décision

### 1. Endpoints en lecture seule

- `GET /api/v1/audit` : page d'événements, triée par `occurredAt` décroissant par défaut.
- `GET /api/v1/audit/{eventId}` : détail d'un événement ; identifiant inconnu → 404 `NOT_FOUND` (« Ressource introuvable. »).
- Aucune opération d'écriture n'est exposée. L'immutabilité reste garantie par le trigger PostgreSQL V11 (`UPDATE`/`DELETE` interdits) et par le contrat applicatif du service d'écriture.

### 2. Filtres et pagination

- Filtres optionnels : `actorId` (UUID), `action`, `entityType`, `outcome` (`SUCCESS`/`FAILURE`), `from`/`to` (horodatage ISO-8601, plage sur `occurredAt`).
- Pagination : `page` (défaut 0), `size` (défaut/plafond selon `PageRequestFactory`), `sort` sur liste blanche `occurredAt, action, entityType, outcome` ; tri par défaut `occurredAt,desc`. Paramètre de tri inconnu → 400 `VALIDATION_ERROR`.

### 3. Autorisation

- Droit requis : `audit:read` (permission seedée V13, accordée au rôle système `ADMIN`).
- Absence d'authentification → 401 `UNAUTHENTICATED`. Droit absent → 403 `ACCESS_DENIED`. Refus par défaut, contrôle serveur (NFR-SEC-02).

### 4. Minimisation et contrat de réponse

- DTO `AuditEventView` : expose `id`, `occurredAt`, `action`, `entityType`, `entityId`, `outcome`, `reason`, `actorId`, `actorType`, `requestId`, `correlationId`, `errorCode`, `beforeData`, `afterData`.
- `beforeData`/`afterData` sont les JSON minimisés déjà écrits par les flux métier (D-02/D-05) : aucun secret (mot de passe, jeton, empreinte) ni donnée personnelle superflue. La consultation ne les enrichit pas.
- Réponse enveloppée `data`/`meta` ; liste paginée via `PageResponse` (`content` + `page`).

### 5. Documentation OpenAPI (N-09)

- Chaque opération déclare résumé, description, paramètres, codes 200/400/401/403 (et 404 pour le détail), schéma et exemple. Sécurité `bearerAuth` posée par `OpenApiCustomizer` (opération non publique).

## Conséquences

- Les événements d'authentification et d'administration produits par E3–E6 deviennent consultables par les comptes disposant de `audit:read`.
- La consultation est en lecture seule et ne modifie pas le journal ; aucune voie d'altération n'est ajoutée.
- Le filtrage `entityType` est appliqué en correspondance partielle (contains) côté requête pour faciliter la recherche ; les autres filtres sont des égalités exactes.

## Alternatives écartées

- **Exposer l'écriture/modification/suppression** : rejeté (ADR-0007, append-only).
- **Filtrage par plage sur d'autres champs que `occurredAt`** : non retenu en E7 (périmètre minimal documenté) ; extensible sans rupture.
- **Contrôle de périmètre organisationnel sur la lecture** : non retenu en E7 — `audit:read` est un droit d'administration globale seedé ADMIN ; à réévaluer si un besoin métier de périmètre audit apparaît.

## Points à confirmer (À VALIDER)

1. **Périmètre de lecture** : la consultation est actuellement gouvernée par le droit global `audit:read` (sans filtrage par organisation/périmètre métier). Confirmer si un administrateur d'organisation doit voir uniquement les événements liés à son périmètre.
2. **Rétention / archivage** : la politique de rétention des événements d'audit n'est pas définie dans E7 (opérationnel/hors code applicatif).
