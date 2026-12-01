<!-- Document ADR-0002-flyway-migrations.md du projet S&E. -->
# ADR-0002 — Flyway comme unique mécanisme de migration

**Statut :** Accepté (validé le 2026-11-30)
**Date :** 2026-11-30
**Sources :** Exigence projet (Flyway only) ; Catalogue p. 40 ; Cahier p. 58.

## Contexte

Le schéma doit être reproductible, versionné et auditable, y compris lors des montées de version et des restaurations. La génération automatique du schéma par l'ORM rend les évolutions non déterministes.

## Décision

- Toutes les évolutions de schéma passent par `src/main/resources/db/migration` (`V<n>__description.sql`).
- `spring.jpa.hibernate.ddl-auto=validate` (ou `none` en production), jamais `update`/`create`.
- Une migration appliquée n'est **jamais** réécrite ; toute correction est une nouvelle migration forward-only.
- Les données de référence (permissions, rôles système) sont versionnées par migration ; les évolutions ultérieures créent de nouvelles versions.
- Aucun secret, compte réel ou mot de passe en clair dans une migration ; le bootstrap admin est une commande documentée et idempotente.
- Avant toute migration en environnement partagé : sauvegarde `pg_dump --format=custom`. En cas d'échec : restauration `pg_restore` ou migration corrective. Flyway Community ne fournit pas de rollback automatique garanti.

## Conséquences

- Historique de schéma lisible et rejouable.
- Tests obligatoires : base vide, montée de version, `validate`, contraintes, restauration.
- Toute modification de schéma exige une revue et une sauvegarde préalable.

## Alternatives écartées

- `ddl-auto=update` : non déterministe, risque de perte de données, pas d'historique.
- Liquibase : possible, mais Flyway est retenu par l'exigence projet.
