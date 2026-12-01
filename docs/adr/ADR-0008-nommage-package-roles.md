<!-- Document ADR-0008-nommage-package-roles.md du projet S&E. -->
# ADR-0008 — Nommage du package racine et des rôles

**Statut :** Accepté (validé le 2026-11-30 — décisions B-13, B-14)
**Date :** 2026-11-30
**Sources :** POM et code existants ; Catalogue p. 41 ; Cahier p. 3–4.

## Contexte

Le package existant `com.example.S.E_backend` contient des majuscules et un underscore, contraires aux conventions Java et gênants pour les imports et la documentation. Les documents utilisent des libellés de rôles hétérogènes (`CHEF DE PROJET` vs `CP`, `BAIL` pour bailleurs/partenaires).

## Décision

- Package racine **`com.ong.se`**, application `SeBackendApplication`.
- Codes de rôles stables : **`ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL`**.
- Les libellés d'affichage (français) restent en base (`name`) et ne servent jamais de clé technique.
- Les capacités (« approbateur », « validateur N1/N2 », « gestionnaire de partage ») sont des **permissions**, pas des rôles.

## Conséquences

- Conventions Java respectées, refactor initial limité (projet quasi vide).
- Les seeds, tests, OpenAPI et le front s'appuient sur des codes stables.
- Un changement ultérieur de code de rôle devient une migration de données, pas une simple édition.

## Alternatives écartées

- Conserver `com.example.S.E_backend` : dette et imports ambigus.
- Utiliser les libellés comme clés : fragile (accents, espaces, renommages).
