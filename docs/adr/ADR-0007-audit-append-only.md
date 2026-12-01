<!-- Document ADR-0007-audit-append-only.md du projet S&E. -->
# ADR-0007 — Journal d'audit append-only

**Statut :** Accepté (validé le 2026-11-30 — décisions D-03, D-05, N-04)
**Date :** 2026-11-30
**Sources :** Catalogue p. 4, p. 7 et p. 40 §14.2 ; Cahier NFR-AUD-01 p. 10 et RG-30 p. 12.

## Contexte

Les actions sensibles (connexions, échecs, changements de rôles/permissions/comptes, accès à l'audit) doivent être traçables, corrélées aux requêtes et non modifiables, tout en minimisant les données personnelles.

## Décision

- Table `audit_events` : `occurred_at` (UTC), `request_id`, `correlation_id`, `actor_id` (référence logique sans FK bloquante), `actor_type`, `action`, `entity_type`, `entity_id`, `outcome`, `reason`, `before_data`, `after_data`, `ip`, `user_agent`, `error_code`.
- **Append-only** : trigger PostgreSQL interdisant `UPDATE` et `DELETE`.
- Écriture dans la même transaction métier lorsque la cohérence l'exige ; sinon mécanisme fiable documenté.
- Avant/après **minimisés** : uniquement les champs utiles, aucune donnée nominative inutile, **aucun secret** (mot de passe, token, clé).
- Consultation via `GET /audit` et `GET /audit/{eventId}`, filtrée, paginée et soumise au RBAC (`audit:read`).
- Rétention à valider avec la politique HAPDP ; purge documentée, jamais de réécriture.

## Conséquences

- Historique fiable et exploitable en investigation.
- Coût de stockage et de trigger à surveiller ; index sur date, acteur, entité et action.
- L'absence de FK sur `actor_id` préserve l'historique mais impose une résolution applicative.

## Alternatives écartées

- Journalisation applicative seule : modifiable, non requêtable, sans garantie d'immuabilité.
- Audit synchrone bloquant toutes les écritures : risque de disponibilité ; à arbitrer au cas par cas.
