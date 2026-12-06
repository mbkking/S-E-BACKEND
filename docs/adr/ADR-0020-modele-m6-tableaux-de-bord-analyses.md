<!-- ADR M6 tableaux de bord et analyses. -->
# ADR-0020 — Modèle M6 tableaux de bord et analyses

## Statut
Accepté (2026-12-06) — finalisation M6 sur données réelles M1/M3/M5/M7/M8/M9.

## Contexte
Catalogue §7 définit des endpoints de dashboards agrégés multi-sources (projets, indicateurs, activités,
bénéficiaires, risques, évaluations, géographie, budget, tendances, exports). Tous les modules sources
(M1/M3/M5/M7/M8/M9) sont désormais livrés. La première version M6 retournait `NOT_AVAILABLE` pour les
domaines non livrés ; cette contrainte a disparu. Il faut fournir des statistiques réelles, cohérentes et
respectueuses des périmètres, sans introduire N+1 ni données fictives.

## Décisions
- **M6-V01 — Données réelles uniquement.** Chaque agrégat lit sa table source métier. `NOT_AVAILABLE`
  reste autorisé au niveau d'une métrique précise quand la source est structurellement absente
  (ex. engagement/dépense sans aucune ligne `budget_lines`, financement obtenu non modélisé). Il n'est
  jamais utilisé pour remplacer une donnée existante.
- **M6-V02 — Agrégats à la requête, sans snapshot.** `DashboardQueryRepository` s'appuie sur
  `NamedParameterJdbcTemplate` et des requêtes bulk par ensemble de projets (pas de N+1). Les agrégats
  indicateurs sont calculés en Java à partir de cibles/réalisations chargées en masse. V58 ajoute les index
  d'agrégation. Aucun cache ni materialized view n'est introduit tant que la mesure de performance ne le
  justifie pas.
- **M6-V03 — Exports synchrones MVP.** `POST /dashboards/export` accepte `format`, `filters` et `section`,
  réutilise le moteur de section et produit CSV/JSON stocké dans `dashboard_export_jobs`. Les jobs restent
  privés à leur créateur. PDF/XLSX restent hors scope.
- **M6-V04 — Périmètre résolu côté service.** La hiérarchie projet > village > commune > département >
  région > organisation et les partages projet actifs sont résolus avant toute agrégation. Une affectation
  géographique ne confère pas l'accès à toute l'organisation. Aucun filtre de sécurité n'est délégué au
  repository d'agrégation.
- **M6-V05 — Contrôle par domaine dans les vues transverses.** `overview`, `portfolio` et `project`
  n'agrègent un domaine que si l'utilisateur détient la permission correspondante (`activity`, `indicator`,
  `beneficiary`, `risk`, `evaluation`, `budget`). Les statuts projets restent visibles. Cela évite les fuites
  d'agrégats dans une vue globale ouverte à plusieurs profils.
- **M6-V06 — Taux recalculés.** Les taux d'atteinte et d'exécution sont recalculés depuis les
  numérateurs/dénominateurs comparables (jamais une moyenne ou somme de taux), en reproduisant la logique
  de calcul M3. Les taux sont regroupés par unité/direction/méthode avant agrégation.
- **M6-V07 — Budget explicite.** Prévision = `projects.budget_amount` ; engagement =
  `budget_lines.committed_amount` ; dépense = `budget_lines.actual_amount` ; disponible = prévu − engagé.
  Sans ligne budgétaire, engagement/dépense/disponible/taux restent `NOT_AVAILABLE` et les montants ne sont
  pas déduits.
- **M6-V08 — Profils dérivés des rôles.** Les profils DIRECTION, COORDINATION, CHEF_PROJET,
  SUIVI_EVALUATION, FINANCE, SUPERVISION, AGENT, ADMINISTRATION, BAIL, LECTEUR sont déduits des rôles ;
  `GET /dashboards/me` expose les sections effectivement accessibles.
- **M6-V09 — RBAC additif.** V58 ajoute `dashboard:overview:read`, `dashboard:filter:read`,
  `dashboard:evaluation:read`, `dashboard:profile:read` et les mappe aux rôles opérationnels ; V59 complète
  les profils (DIR exécution/géographie, COORD bénéficiaires/tendances, CP indicateurs/géographie, SE
  exécution, SUP exécution/géographie). V26/V27 ne sont pas réécrites. ADMIN reste exclu des droits métier
  conformément à V52.

## Conséquences
- Les dashboards reflètent l'état réel des modules sources, avec des contrats stables.
- Le coût des agrégats est borné par des requêtes bulk et des index ; une optimisation par snapshot pourra
  être ajoutée si les volumes l'exigent.
- Les vues transverses ne divulguent que les domaines autorisés pour l'utilisateur.
- L'absence de source (lignes budgétaires, financement obtenu) est explicite et ne produit pas de fausses
  valeurs.
