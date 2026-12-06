<!-- Document ADR-0017-modele-indicateurs-m3.md : decisions de modele pour le module M3 indicateurs. -->
# ADR-0017 — Modèle indicateurs M3

**Statut :** Accepté  
**Date :** 2026-12-02 (révisé 2026-12-06, lot M3-FINAL)  
**Sources :** Catalogue API §4 p.14-16 ; CDC BF-M3-01..06, RG-07..12, RG-21, RG-22.

## Contexte

Le module M3 doit couvrir tout le cycle de vie d'un indicateur : définition, valeurs de référence, cibles périodiques et désagrégées, réalisations avec validation, calculs d'atteinte et analyse. La livraison initiale (V20/V21) couvrait le CRUD, mais laissait ouverts la direction `DECREASE`, la protection des données validées, les cibles multiples par désagrégation et l'historique.

## Décisions

1. **Indicateur** lié au projet M1 (`project_id` FK), unicité `code` par projet. Métadonnées complètes : `indicator_type`, `means_of_verification`, `manager_id`, `baseline_date`, `status` (`ACTIVE/INACTIVE/ARCHIVED`) et `calculation_version`.
2. **Cibles** par période (`period_type`, `period_start`, `period_end`, `target_value`) avec contrôle de non-chevauchement pour une même granularité **et** une même désagrégation. Les cibles de périodes différentes sont conservées : une nouvelle période n'écrase jamais les précédentes.
3. **Désagrégations** portées par l'indicateur (dimension + valeurs JSON). Une cible ou une réalisation peut référencer une désagrégation et une valeur. La suppression d'une désagrégation utilisée est refusée (409).
4. **Réalisations** avec workflow `SUBMITTED → VALIDATED/REJECTED` ; seules les `VALIDATED` comptent dans la performance officielle. Le déclarant ne peut pas valider/rejeter sa propre réalisation (RG-21). Une réalisation `VALIDATED` est immuable (409) ; une correction `PATCH` hors `VALIDATED` la remet en `SUBMITTED`.
5. **Calculs directionnels** : `INCREASE = réalisé/cible×100`, `DECREASE = cible/réalisé×100`, cible nulle/absente => `N/A`, réalisé nul en `DECREASE` => 100. Progression calculée depuis la baseline. Aucune division par zéro.
6. **Agrégations** des réalisations validées : `SUM_VALIDATED` (défaut), `AVERAGE_VALIDATED`, `LAST_VALIDATED`, `COUNT_VALIDATED`, `MIN_VALIDATED`, `MAX_VALIDATED`. L'agrégation multi-indicateurs exige le même projet, la même unité, le même sens et la même méthode.
7. **Historique append-only** (`indicator_history`) pour la création/modification de l'indicateur, les cibles, désagrégations, réalisations et recalculs.
8. **Liens M2** : association via `logframe_result_indicators` (API M2), lecture inverse `GET /indicators/{id}/results`.
9. **Exports** : JSON livré ; CSV/XLSX/PDF renvoient 400 explicite (hors périmètre de ce lot).

## Conséquences

- Migration additive **V55**, sans réécriture de V20/V21 ; données existantes conservées (`active=false` => `INACTIVE`).
- `calculationVersion` est incrémentée lorsque le sens ou la méthode de calcul change, afin de tracer la formule appliquée aux calculs.
- Les permissions `indicator:validate_realisation` sont étendues à `CP`, `COORD`, `DIR` (SE déjà couvert), sans élargir les droits d'ADMIN.
- Les tests M3 couvrent valeurs nulles, unités incompatibles, périodes, cibles multiples, chevauchements, workflow, correction, immutabilité, calculs `INCREASE`/`DECREASE`, désagrégations, statistiques et agrégats.
