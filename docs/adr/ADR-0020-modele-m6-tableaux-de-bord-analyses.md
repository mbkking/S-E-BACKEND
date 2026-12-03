<!-- ADR M6 tableaux de bord et analyses. -->
# ADR-0020 — Modèle M6 tableaux de bord et analyses

## Statut
Proposé (2026-12-03) — en attente validation M6-V01..V05.

## Contexte
Catalogue §7 définit des endpoints de dashboards agrégés multi-sources (projets, indicateurs, activités, bénéficiaires, risques, géographie, budget, tendances, exports). Les modules M1/M3/M5 sont disponibles ; M7/M8/M9 ne sont pas livrés.

## Décisions proposées
- **M6-V01** : MVP partiel par disponibilité source. Endpoints M7/M8/M9-dépendants retournent structure valide avec `sourceStatus=NOT_AVAILABLE` / listes vides, sans données fictives.
- **M6-V02** : calcul à la requête MVP, pas de snapshot persistant. Optimisation ultérieure par snapshots/jobs si nécessaire.
- **M6-V03** : export async minimal avec `ExportJob` (PENDING/READY/FAILED), génération CSV/JSON MVP, lien signé/local MVP.
- **M6-V04** : contrôle d’accès par `ScopeGuard` + permissions `dashboard:*` mappées aux rôles indicatifs Catalogue.
- **M6-V05** : géographie basée sur `project_zones` et agrégats disponibles.

## Conséquences
- Livrer M6 sans bloquer sur M7/M8/M9, avec contrats explicites.
- Risque perf sur agrégats à la requête ; à mesurer et optimiser si besoin.
- Les endpoints budget/bénéficiaires/risques devront être enrichis lorsque M7/M8/M9 seront livrés.
