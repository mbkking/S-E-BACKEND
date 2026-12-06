<!-- Document M6_RECETTE_INVENTAIRE.md : inventaire recette du Module 6 Tableaux de bord et analyses. -->
# Recette — Module 6 (M6) Tableaux de bord et analyses

## Métadonnées
- Module : M6 — Tableaux de bord et analyses
- Branche : `main`
- Statut : LIVRÉ / VALIDÉ
- Date : 2026-12-06
- Source : Catalogue API §7 p.24-25

## Livré
- V58 (additive, Flyway 57→58) : 4 permissions (`dashboard:overview:read`, `dashboard:filter:read`,
  `dashboard:evaluation:read`, `dashboard:profile:read`), mappings rôles opérationnels (jamais ADMIN) et
  13 index d'agrégation. V26/V27 conservées.
- V59 (additive, Flyway 58→59) : complète les mappings de profils (DIR exécution/géographie, COORD
  bénéficiaires/tendances, CP indicateurs/géographie, SE exécution, SUP exécution/géographie), toujours
  sans ADMIN.
- Agrégats réels M1 (projets/zones/bailleurs), M3 (indicateurs/cibles/réalisations), M5 (activités/
  avancements/retards/actions correctives), M7 (évaluations/recommandations), M8 (bénéficiaires/ménages/
  interventions), M9 (risques/mitigations).
- Budget : prévu (`projects.budget_amount`), engagé (`budget_lines.committed_amount`), dépensé
  (`budget_lines.actual_amount`), disponible et taux ; `NOT_AVAILABLE` ciblé sans ligne budgétaire.
- Endpoints : `overview`, `portfolio`, `projects/{id}`, `indicators`, `activities`, `beneficiaries`,
  `risks`, `evaluations`, `geography`, `zones`, `periods`, `series`, `breakdown`, `filters`, `me`,
  `budget`, `trends`, `export`, `exports/{id}`, `exports/{id}/download`.
- Périmètre : projet > village > commune > département > région > organisation + partages projet actifs.
- Profils : DIRECTION, COORDINATION, CHEF_PROJET, SUIVI_EVALUATION, FINANCE, SUPERVISION, AGENT,
  ADMINISTRATION, BAIL, LECTEUR ; sections filtrées par permissions.
- Vues transverses (`overview`, `portfolio`, `project`) gatées par permission de domaine pour éviter les
  fuites d'agrégats.
- Exports synchrones CSV/JSON par `section`, privés au créateur ; l'export vérifie en plus la permission de
  la section demandée (pas de contournement de lecture via `dashboard:export:create`).

## Vérification
- `.\mvnw.cmd -q -DskipTests compile` : BUILD SUCCESS.
- `.\mvnw.cmd -q -DskipTests test-compile` : BUILD SUCCESS.
- `.\mvnw.cmd "-Dtest=DashboardIntegrationTest" test` : 9/9 PASS.
- `.\mvnw.cmd "-Dtest=RbacSeedInvariantsTest" test` : 4/4 PASS.
- `.\mvnw.cmd -B verify` : BUILD SUCCESS, **347 tests**, 0 échec, 0 erreur.

### Couverture des tests M6 (`DashboardIntegrationTest`)
- Vue globale : statuts projets, activités, bénéficiaires, risques, actions correctives, évaluations,
  budget et indicateurs réels.
- Budget : distinction prévu/engagé/dépensé/disponible, `NOT_AVAILABLE` sans lignes, financement obtenu
  marqué indisponible.
- Indicateurs : taux recalculé depuis réalisations validées / cibles ; répartition par niveau.
- Zones/géographie : roll-up activités, bénéficiaires, interventions et budget par région/village.
- Séries/périodes : granularité mensuelle et agrégats temporels.
- Profils/filtres : profil DIRECTION, sections et permissions, filtres disponibles dans le périmètre.
- Périmètres : utilisateur chef de projet restreint à son projet ; 404 hors périmètre.
- RBAC : 403 sans permission ; ADMIN technique exclu des vues métier.
- Exports : section `indicators`, téléchargement CSV, accès inter-utilisateur refusé (404), export d'une
  section non autorisée refusé (403).

## Résidus
- Export PDF/XLSX non implémenté (MVP CSV/JSON).
- Financement obtenu non modélisé → métrique `NOT_AVAILABLE`.
- Pas de snapshot persistant ni cache (M6-V02) ; optimisation à prévoir si les volumes l'exigent.
