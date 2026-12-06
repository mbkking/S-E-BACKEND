<!-- Document de cadrage M6 Tableaux de bord et analyses. -->
# Cadrage M6 — Tableaux de bord et analyses

## Métadonnées
- Module : M6 — Tableaux de bord et analyses
- Source : Catalogue API §7 p.24-25
- Branche : `main`
- Statut : LIVRÉ / FINALISÉ (données réelles M1/M3/M5/M7/M8/M9)
- Date de finalisation : 2026-12-06

## Périmètre Catalogue (§7)
Le dashboard expose des agrégats autorisés sur projets, budgets, activités, bénéficiaires, indicateurs,
risques, évaluations et couverture géographique. Aucun agrégat n'est simulé : chaque métrique provient
d'une source métier réelle, ou porte explicitement `sourceStatus=NOT_AVAILABLE` lorsque la source
n'existe pas pour le périmètre demandé (ex. aucune ligne budgétaire).

### Règles métier / validations (SOURCE Catalogue §7)
- Filtres communs : organisation, projets, période, région, département, commune, village, composante,
  bailleur, statut, niveau de résultat, profil.
- Afficher séparément taux d'atteinte indicateur et taux d'exécution physique.
- Tout agrégat indique période, unité, source, date de mise à jour (`generatedAt`) et statut de validation.
- Appliquer les droits de périmètre et de confidentialité aux agrégats comme aux exports.
- Ne jamais additionner des taux : recalculer depuis numérateurs et dénominateurs agrégés comparables.
- Distinguer budget prévu, financement obtenu, engagement et dépense ; ne jamais déduire une dépense
  sans lignes budgétaires réelles.

### Endpoints exposés
| Méthode | Endpoint | Fonction / paramètres principaux | Droits |
|---|---|---|---|
| GET | `/dashboards/overview` | vue globale multi-domaines filtrée par permissions | `dashboard:overview:read` |
| GET | `/dashboards/portfolio` | portefeuille projets autorisés | `dashboard:portfolio:read` |
| GET | `/dashboards/projects/{projectId}` | dashboard d'un projet (périmètre vérifié) | `dashboard:project:read` |
| GET | `/dashboards/indicators` | performance par indicateur/période (calcul M3) | `dashboard:indicator:read` |
| GET | `/dashboards/activities` | planifié/réalisé/retard/achevé/actions correctives | `dashboard:activity:read` |
| GET | `/dashboards/beneficiaries` | ménages, individus, uniques, direct/indirect, âge/sexe | `dashboard:beneficiary:read` |
| GET | `/dashboards/risks` | criticité, statut, mesures d'atténuation | `dashboard:risk:read` |
| GET | `/dashboards/evaluations` | évaluations et recommandations M7 | `dashboard:evaluation:read` |
| GET | `/dashboards/geography` | couverture par niveau administratif | `dashboard:geography:read` |
| GET | `/dashboards/zones` | analyse par zone (`zoneLevel`) | `dashboard:geography:read` |
| GET | `/dashboards/periods` | analyse par période (`granularity`) | `dashboard:overview:read` |
| GET | `/dashboards/series` | séries temporelles (`granularity`) | `dashboard:trend:read` |
| GET | `/dashboards/breakdown` | répartition par dimension (`groupBy`) | `dashboard:overview:read` |
| GET | `/dashboards/filters` | valeurs de filtres disponibles dans le périmètre | `dashboard:filter:read` |
| GET | `/dashboards/me` | profil et sections accessibles | `dashboard:profile:read` |
| GET | `/dashboards/budget` | prévu / engagé / dépensé / disponible | `dashboard:budget:read` |
| GET | `/dashboards/trends` | tendances agrégées | `dashboard:trend:read` |
| POST | `/dashboards/export` | export CSV/JSON d'une `section` filtrée | `dashboard:export:create` |
| GET | `/dashboards/exports/{jobId}` | état de l'export (propriétaire uniquement) | `dashboard:export:read` |
| GET | `/dashboards/exports/{jobId}/download` | téléchargement du fichier | `dashboard:export:read` |

### Contrats JSON de référence
- `DashboardFilter` : `projectIds`, `from`, `to`, `regionIds`, `componentIds`, `groupBy`, `organizationId`,
  `donorId`, `statuses`, `indicatorLevels`, `zoneLevel`, `granularity`, `indicatorIds`, `profile`.
- `DashboardSectionView` : `section`, `profile`, `scope`, `period`, `generatedAt`, `sourceStatus`, `metrics`,
  `details`.
- `MetricView` : `metric`, `period`, `unit`, `value`, `numerator`, `denominator`, `source`, `updatedAt`,
  `validationStatus`, `sourceStatus`.

## Dépendances / disponibilité des données
- M1 Projets : DISPONIBLE (projets, composants, activités, zones, bailleurs, partages).
- M3 Indicateurs : DISPONIBLE (indicateurs/cibles/réalisations) ; taux recalculés depuis les valeurs validées.
- M5 Exécution : DISPONIBLE (avancements, statuts activité, blocages, retards, actions correctives).
- M7 Évaluations : DISPONIBLE (évaluations, recommandations).
- M8 Bénéficiaires : DISPONIBLE (bénéficiaires, ménages, interventions).
- M9 Risques : DISPONIBLE (risques, criticité, mesures d'atténuation).
- Budget : `projects.budget_amount` (prévu), `budget_lines.committed_amount` (engagé),
  `budget_lines.actual_amount` (dépensé). Financement obtenu non modélisé → `NOT_AVAILABLE` ciblé.

## Décisions retenues
- **M6-V01 (données réelles)** : tous les domaines livrés sont agrégés depuis leurs tables métier ;
  `NOT_AVAILABLE` uniquement lorsque la source est absente, jamais pour masquer une donnée existante.
- **M6-V02 (calcul à la requête)** : agrégats SQL/JPA en lecture seule, sans snapshot persistant ; index
  d'agrégation ajoutés par V58.
- **M6-V03 (exports)** : export synchrone MVP CSV/JSON réutilisant le moteur de section ; `section` exposé
  dans `CreateExportRequest` ; jobs stockés dans `dashboard_export_jobs`.
- **M6-V04 (périmètre/accès)** : résolution de périmètre côté service (projet > village > commune >
  département > région > organisation + partages actifs) ; une affectation géographique n'accorde pas
  toute l'organisation. `@PreAuthorize` par permission et filtrage par domaine dans les vues transverses.
- **M6-V05 (géographie)** : couverture basée sur `project_zones` + agrégats activités/bénéficiaires/
  interventions/budget, par niveau région/département/commune/village.
- **M6-V06 (profils)** : profils DIRECTION, COORDINATION, CHEF_PROJET, SUIVI_EVALUATION, FINANCE,
  SUPERVISION, AGENT, ADMINISTRATION, BAIL, LECTEUR ; sections filtrées par permissions effectives.
- **M6-V07 (RBAC)** : V58 ajoute 4 permissions et mappe les rôles opérationnels ; V59 complète les profils
  (DIR exécution/géographie, COORD bénéficiaires/tendances, CP indicateurs/géographie, SE exécution, SUP
  exécution/géographie). ADMIN reste strictement technique et n'obtient aucun droit métier dashboard.

## Hors scope M6
- BI/OLAP externe, cache distribué, streaming, materialized views complexes, PDF/XLSX avancé.
- Financement obtenu tant que le modèle de financement n'est pas livré.

## Critères de sortie
- Endpoints et contrats stables documentés.
- Agrégats réels M1/M3/M5/M7/M8/M9 et budgets distincts.
- Périmètres et permissions vérifiés par tests d'intégration inter-utilisateurs.
- OpenAPI exporté et documentation alignée.
