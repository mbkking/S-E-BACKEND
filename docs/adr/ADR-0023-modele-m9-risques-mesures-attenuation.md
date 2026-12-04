<!-- ADR M9 risques et mesures d'attenuation. -->
# ADR-0023 — Modèle M9 risques et mesures d’atténuation

## Statut
Accepté (2026-12-04) — M9-V01..V06 validés, MVP implémenté/testé.

## Contexte
Catalogue §10 définit registre risques, évaluations probabilité/impact, mesures d’atténuation, liens correctifs, close/reopen et heatmap.

## Décisions proposées
- **M9-V01** : échelle 1-5, criticité produit, seuils MVP fixes.
- **M9-V02** : statuts risque `OPEN, UNDER_MONITORING, MITIGATED, CLOSED`.
- **M9-V03** : liens optionnels activité/résultat/correctif/risque résiduel.
- **M9-V04** : historisation par `risk_assessments` + audit.
- **M9-V05** : mesures `PLANNED, IN_PROGRESS, DONE, CANCELLED`, preuve UUID souple M10.
- **M9-V06** : heatmap agrégée par probabilité×impact.

## Conséquences
- MVP simple et compatible M5 corrective actions.
- Seuils configurables et liens résultat avancés différés.
