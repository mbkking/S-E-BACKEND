<!-- Document ADR-0001-monolithe-modulaire.md du projet S&E. -->
# ADR-0001 — Monolithe modulaire organisé par fonctionnalité

**Statut :** Accepté (validé le 2026-11-30)
**Date :** 2026-11-30
**Sources :** Cahier des charges §10.1 p. 54 ; Catalogue API p. 44 (contrats, entités non exposées).

## Contexte

Le socle doit porter l'authentification, le RBAC, l'administration et l'audit, puis être étendu par des modules métier (M1–M10). Un découpage par couche technique globale (`controllers`, `services`, `repositories`) rendrait les frontières floues et favoriserait les cycles de dépendances.

## Décision

- Un **monolithe modulaire** Spring Boot, découpé **par fonctionnalité** : `common`, `identity`, `organization`, `reference`, `project`, `audit`, puis les modules métier.
- À l'intérieur d'un module : `api → application → domain`, `infrastructure → domain`.
- Les modules métier peuvent lire les référentiels (`organization`, `reference`, `project`), jamais l'inverse.
- Aucune entité JPA exposée : DTO en entrée/sortie ; les contrôleurs ne portent pas de règle métier.
- Les dépendances transversales passent par des ports (ex. `AuditPort`) pour éviter les cycles.

## Conséquences

- Frontières explicites, tests par module, extraction ultérieure possible.
- Discipline d'imports nécessaire ; à vérifier par revue et, si possible, par un test d'architecture.
- Un peu plus de classes (DTO, mappers) qu'un découpage purement technique.

## Alternatives écartées

- Découpage par couches techniques : cycles et couplage fort à mesure que les modules arrivent.
- Microservices : complexité opérationnelle injustifiée pour le périmètre et l'équipe.
