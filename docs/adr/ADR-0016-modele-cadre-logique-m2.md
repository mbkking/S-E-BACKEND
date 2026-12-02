<!-- Document ADR-0016-modele-cadre-logique-m2.md : decisions de modele pour le module M2 cadre logique. -->
# ADR-0016 — Modèle cadre logique M2

**Statut :** Proposé (à valider avant M2-E1)  
**Date :** 2026-12-02  
**Sources :** Catalogue API §3 p.12-13 ; CDC BF-M2-01..05 ; dépendances M1/M3/M9.

## Contexte

M2 nécessite des logframes versionnés par projet, des résultats hiérarchiques, des liens vers activités M1, indicateurs M3 et risques M9. M3/M9 ne sont pas encore implémentés.

## Décisions proposées

1. **Versioning** : `logframes` porte `project_id`, `version_number`, `status` (`DRAFT`,`PUBLISHED`). La publication fige la version ; une nouvelle version brouillon peut être créée par copie depuis une version publiée.
2. **Immutabilité publiée** : PATCH/résultats/hypothèses/liens refusés si logframe non DRAFT (409).
3. **Liens M1** : `result_activities.activity_id` FK vers `project_activities`.
4. **Liens M3/M9 futurs** : `result_indicators.indicator_id` et `result_risks.risk_id` en UUID sans FK dure tant que modules absents.
5. **Export** : endpoint exposé ; implémentation initiale peut retourner 501 NOT_IMPLEMENTED ou export JSON simple selon arbitrage (À VALIDER).

## Conséquences

- Permet M2 sans bloquer sur M3/M9.
- Nécessite migration additive ultérieure pour ajouter FK quand M3/M9 existent.
- Publication doit être transactionnelle et auditée.

## Validation requise

Confirmer V01-V05 avant M2-E1.
