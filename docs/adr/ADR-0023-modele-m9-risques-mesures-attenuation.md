<!-- ADR M9 risques et mesures d’attenuation. -->
# ADR-0023 — Modèle M9 risques et mesures d’atténuation

## Statut
Accepté (2026-12-06) — finalisé (2026-12-06) : M9-V01..V08 validés, cycle de vie complet implémenté/testé.

## Contexte
Catalog §10 définit registre risques, évaluations probabilité/impact, mesures d’atténuation, liens correctifs, close/reopen et heatmap.

## Décisions
- **M9-V01** : échelle 1-5, criticité = probabilité × impact, seuils MVP fixes (LOW<=4, MEDIUM<=9, HIGH<=15, CRITICAL<=25) ; non configurable sans arbitrage métier.
- **M9-V02** : statuts risque `OPEN, UNDER_MONITORING, MITIGATED, CLOSED`.
- **M9-V03** : liens optionnels activité/résultat/correctif/risque résiduel ; action corrective validée dans le même projet.
- **M9-V04** : historisation append-only via table `risk_history` (sujets `RISK`, `ASSESSMENT`, `MITIGATION`, `MITIGATION_UPDATE`) + audit.
- **M9-V05** : mesures `PLANNED, IN_PROGRESS, DONE, CANCELLED`, progression 0-100, budget, outcome, vérification.
- **M9-V06** : heatmap agrégée par probabilité×impact sur le périmètre projet.
- **M9-V07** : risque résiduel évalué via type `RESIDUAL` (probabilité/impact/criticité).
- **M9-V08** : permissions complémentaires `risk:history:read`, `risk:status:update`, `risk:verify_mitigation`, `risk:assess_residual` ; mappings opérationnels DIR/COORD/CP/SE/SUP ; ADMIN exclu.

## Conséquences
- MVP simple et compatible M5 corrective actions.
- Seuils configurables et liens résultat avancés différés.
- Migration additive V64 (schéma/historique) et V65 (permissions/mappings) sans réécrire V32/V33.
