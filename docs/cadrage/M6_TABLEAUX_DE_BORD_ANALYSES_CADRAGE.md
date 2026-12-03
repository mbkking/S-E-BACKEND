<!-- Document de cadrage M6 Tableaux de bord et analyses. -->
# Cadrage M6 — Tableaux de bord et analyses

## Métadonnées
- Module : M6 — Tableaux de bord et analyses
- Source : Catalogue API §7 p.24-25
- Branche : `m6-tableaux-de-bord-analyses`
- Statut : LIVRÉ (E0 cadrage, en attente validation arbitrages)
- Date : 2026-12-03

## Périmètre Catalogue (§7)
Le dashboard expose des agrégats autorisés sur projets, budgets, activités, bénéficiaires, indicateurs, risques et couverture géographique.

### Règles métier / validations (SOURCE Catalogue §7)
- Filtres communs : projet, période, région, département, commune, village, composante.
- Afficher séparément taux d’atteinte indicateur et taux d’exécution physique.
- Tout agrégat indique période, unité, source, date de mise à jour et statut de validation.
- Appliquer les droits de périmètre et de confidentialité aux agrégats comme aux exports.
- Ne jamais additionner des taux : recalculer depuis numérateurs et dénominateurs agrégés comparables.

### Endpoints Catalogue
| Méthode | Endpoint | Fonction / paramètres principaux | Droits indicatifs |
|---|---|---|---|
| GET | `/dashboards/portfolio` | filtres globaux autorisés | DIR / COORD |
| GET | `/dashboards/projects/{projectId}` | indicateurs projet et exécution | CHEF DE PROJET / SE / lecture autorisée |
| GET | `/dashboards/indicators` | performance par indicateur/période | SE / DIR / COORD |
| GET | `/dashboards/activities` | planifié/réalisé/retard/achevé | CHEF DE PROJET / COORD |
| GET | `/dashboards/beneficiaries` | ménages, individus, uniques, direct/indirect | SE / DIR agrégé |
| GET | `/dashboards/risks` | criticité, statut, tendances | CHEF DE PROJET / COORD / DIR |
| GET | `/dashboards/geography` | couverture par niveau administratif | COORD / SE |
| GET | `/dashboards/budget` | budget approuvé et agrégats autorisés | FIN / DIR selon droit |
| GET | `/dashboards/trends` | séries temporelles et comparaisons | SE / DIR |
| POST | `/dashboards/export` | exporter les données du dashboard selon filtres | Droit export |
| GET | `/dashboards/exports/{jobId}` | état et lien de téléchargement signé | Créateur |

### Contrats JSON de référence (SOURCE)
Filtres communs : `projectIds`, `from`, `to`, `regionIds`, `componentIds`, `groupBy`.
Métrique : `metric`, `period`, `unit`, `value`, `numerator`, `denominator`, `source`, `updatedAt`, `validationStatus`.

## Dépendances / disponibilité des données
- M1 Projets : DISPONIBLE (projets, composants, activités, zones).
- M3 Indicateurs : DISPONIBLE (indicateurs/cibles/réalisations/performance).
- M5 Exécution : DISPONIBLE (avancements, statuts activité, actions correctives).
- M7 Budget/financier : **NON LIVRÉ** — endpoint `/dashboards/budget` en MVP limité aux champs budget projet déjà présents ou réponse explicite "source non disponible".
- M8 Bénéficiaires : **NON LIVRÉ** — `/dashboards/beneficiaries` retourne agrégat vide explicite / 501 contractuel à arbitrer.
- M9 Risques : **NON LIVRÉ** — `/dashboards/risks` idem.

## Arbitrages proposés (à valider avant M6-E1)
- **M6-V01 (MVP dépendances)** : implémenter complètement portfolio/projects/indicators/activities/trends/geography sur données M1/M3/M5 ; beneficiaries/risks/budget retournent structure valide avec `sourceStatus=NOT_AVAILABLE` et métriques vides tant que M7/M8/M9 non livrés (pas de fausses données).
- **M6-V02 (modèle)** : pas de snapshot persistant MVP ; agrégats calculés à la requête (requêtes SQL/JPA). `AggregateSnapshot` différé si perf insuffisante.
- **M6-V03 (exports)** : `POST /dashboards/export` crée un `ExportJob` async minimal (statut PENDING/READY/FAILED) et `GET /exports/{jobId}` expose état ; génération fichier CSV/JSON MVP, PDF/XLSX différé. Lien signé simulé/local MVP.
- **M6-V04 (périmètre/accès)** : `ScopeGuard` sur projectIds/org ; endpoints globaux filtrés par projets accessibles. Droits indicatifs mappés aux permissions `dashboard:*` et rôles existants (DIR/COORD/CP/SE/FIN selon endpoint).
- **M6-V05 (géographie)** : couverture basée sur `project_zones` M1 + agrégats activité/indicateur disponibles ; niveaux région/département/commune/village.

## Hors scope M6-E0/E1
- BI/OLAP externe, cache distribué, streaming, materialized views complexes, PDF/XLSX avancé.
- Données M7/M8/M9 réelles tant que modules non livrés.

## Critères de sortie E0
- Cadrage + ADR créés.
- SUIVI mis à jour.
- Arbitrages M6-V01..V05 soumis à validation.
