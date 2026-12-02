<!-- Document ADR-0017-modele-indicateurs-m3.md : decisions de modele pour le module M3 indicateurs. -->
# ADR-0017 — Modèle indicateurs M3

**Statut :** Proposé (à valider avant M3-E1)  
**Date :** 2026-12-02  
**Sources :** Catalogue API §4 p.14-16 ; CDC BF-M3-01..06, RG-07..12, RG-22.

## Décisions proposées
1. **Indicateur** lié à projet M1 (`project_id` FK). Unicité code indicateur par projet.
2. **Cibles** par période avec contrôle non-chevauchement pour même granularité.
3. **Réalisations** avec workflow `DRAFT/SUBMITTED/VALIDATED/REJECTED`; seules VALIDATED comptent dans performance officielle.
4. **Direction** `INCREASE/DECREASE`; DECREASE nécessite formule paramétrée (V01) - calcul simplifié initial documenté.
5. **Exports** json/csv initial, pdf/xlsx stub ou différé (V03).

## Conséquences
- Permet intégration M2 via liens UUID déjà prévus.
- Calcul performance initial limité à SUM_VALIDATED; extension versioning formule en incrément.
