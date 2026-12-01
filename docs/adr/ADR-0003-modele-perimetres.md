<!-- Document ADR-0003-modele-perimetres.md du projet S&E. -->
# ADR-0003 — Modèle de périmètre : organisation, projet, zone géographique

**Statut :** Accepté (validé le 2026-11-30 — décisions B-01, B-02, B-03, B-09)
**Date :** 2026-11-30
**Sources :** Catalogue p. 4–6 (filtres géographiques, périmètres) et p. 41 ; Cahier p. 3–4 et MLD p. 55.

## Contexte

Les documents exigent plusieurs rôles par utilisateur, limités par organisation, projet et éventuellement zone. Le MLD ne contient ni table `organizations` ni modèle géographique normalisé : `utilisateur_role` ne porte qu'un `projet_id`, tandis que le catalogue filtre par région/département/commune/village. Le Module 0 doit affecter des rôles par projet alors que la table `projects` appartient à M1.

## Décision

- Créer une table `organizations` minimale, avec une organisation par défaut. Pas de multi-tenant exposé en V1.
- Normaliser la géographie : `regions → departments → communes → villages`, avec clés étrangères et codes uniques par parent.
- Créer une table `projects` minimale comme **ancre de périmètre** (`id`, `organization_id`, `code`, `name`, `active`, audit), sans API métier ; M1 l'enrichira.
- `user_role_assignments` porte `organization_id` obligatoire, `project_id` optionnel et **au plus un** niveau géographique (`region_id`/`department_id`/`commune_id`/`village_id`), via `CHECK (num_nonnulls(...) <= 1)`.
- Le contrôle effectif combine rôle + organisation + projet + zone. Refus par défaut hors périmètre.
- L'ADMIN ne reçoit qu'une permission bornée `project:read_metadata` (id, code, nom) pour affecter les périmètres, sans accès aux données métier.

## Conséquences

- Modèle de périmètre cohérent et testable ; pas de refonte à l'arrivée de M1.
- Migrations supplémentaires (organisations, géographie, ancre projet).
- La sémantique exacte (« zone » = un nœud géographique ou un ensemble ?) reste à confirmer métier.

## Alternatives écartées

- Réutiliser `zone_intervention` en texte libre du MLD : pas d'intégrité référentielle ni de filtrage fiable.
- Attendre M1 pour créer `projects` : bloquerait l'affectation de rôles par projet dès le socle.
- Multi-tenant complet : hors périmètre, complexité prématurée.
