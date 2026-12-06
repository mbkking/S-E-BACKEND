<!-- Document M2_CADRE_LOGIQUE_CADRAGE.md : cadrage du Module 2 Cadre logique et théorie du changement. -->
# Cadrage — Module 2 (M2) Cadre logique et théorie du changement

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M2 — Cadre logique et théorie du changement |
| Branche | `m2-cadre-logique-theorie-du-changement` |
| Statut | FINALISÉ (V54, 2026-12-06) |
| Date | 2026-12-06 |
| Sources | `Catalogue_API.pdf` §3 p.12-13 ; `Cahier_des_charges.pdf` BF-M2-01..05, §7.2.2, §7.5.2, §7.3.3, §18.4 ; ADR-0016 |
| Dépendances | M1 (projets/activités/objectifs) ; M3 indicateurs (références UUID) ; M9 risques (références UUID) |

## 2. Objectif

Formaliser la logique d’intervention par projet : versions de cadre logique, résultats hiérarchisés (IMPACT/EFFET/PRODUIT), activités M1, objectifs M1, indicateurs M3, sources de vérification, hypothèses et conditions externes, risques M9, théorie du changement, workflow soumission/validation/publication, historique et versionnement.

Le module est autonome mais expose des identifiants stables exploitables par M3 (indicateurs), M4 (collecte), M5 (exécution), M6 (évaluation) et M7 (rapports).

## 3. Modèle métier

| Niveau | Entité | Rattachement |
|---|---|---|
| Impact | `logframe_results` (`level=IMPACT`) | 1 seul par version de cadre logique ; aucun parent |
| Effet | `logframe_results` (`level=EFFET`) | parent = l’IMPACT |
| Produit | `logframe_results` (`level=PRODUIT`) | parent = un EFFET |
| Activité | `project_activities` (M1) | liée à un ou plusieurs résultats via `logframe_result_activities` ; reste une entité M1 distincte |

Chaque résultat est rattaché à un `logframe`, lui-même rattaché à un `project`. Le périmètre projet est vérifié sur toutes les opérations (`ScopeGuard`).

## 4. Résultats

Un résultat porte : code, intitulé, description, niveau, ordre (`sort_order`), résultat parent, cadre logique/projet, responsable (`manager_id`), période (`start_date`/`end_date`), statut (`PLANIFIE`, `EN_COURS`, `ATTEINT`, `ABANDONNE`), sources de vérification et historique.

Contraintes appliquées :

- code unique par version de cadre logique (insensible à la casse + index unique partiel en base) ;
- un seul IMPACT par version, IMPACT sans parent ;
- EFFET obligatoirement rattaché à l’IMPACT ; PRODUIT obligatoirement rattaché à un EFFET ;
- un résultat ne peut pas être son propre parent ni changer de niveau si ses enfants deviennent incompatibles ;
- dates cohérentes (`start_date <= end_date`) validées avant toute mutation ;
- responsable limité aux utilisateurs de l’organisation du projet ;
- suppression d’un parent refusée tant qu’il possède des enfants ;
- toute création/modification/suppression est tracée dans `logframe_history` et dans l’audit.

## 5. Théorie du changement

Portée directement par le cadre logique, sans table redondante :

- `problem_statement` : problématique initiale ;
- `causes` : causes identifiées ;
- `expected_changes` : changements attendus ;
- `result_chain` : narration de la chaîne de résultats (la structure causale reste portée par les résultats) ;
- `external_conditions` : conditions externes de réussite ;
- hypothèses typées (`HYPOTHESIS` / `EXTERNAL_CONDITION`) au niveau résultat ;
- risques liés au niveau résultat (références M9) ;
- liens activité → résultat matérialisant les interventions qui contribuent aux changements.

L’endpoint `GET /logframes/{id}/theory-of-change` agrège ces éléments (résultats, hypothèses, changements, interventions) pour le frontend.

## 6. Cadre logique et associations

| Association | Table | Contrainte |
|---|---|---|
| Résultat → activités M1 | `logframe_result_activities` | FK dure `project_activities` ; activité du même projet |
| Résultat → objectifs M1 | `logframe_result_objectives` | FK dure `project_objectives` ; objectif du même projet |
| Résultat → indicateurs M3 | `logframe_result_indicators` | UUID sans FK dure (M2-V02) |
| Résultat → risques M9 | `logframe_result_risks` | UUID sans FK dure (M2-V03) |
| Résultat → hypothèses | `logframe_assumptions` | FK dure, suppression en cascade |
| Résultat → sources de vérification | `verification_sources` | texte libre obligatoire pour chaque PRODUIT à la soumission |

La soumission exige : 1 IMPACT, une chaîne IMPACT → EFFET → PRODUIT complète, au moins 1 PRODUIT par EFFET, au moins 1 indicateur et des sources de vérification par PRODUIT, et au moins une hypothèse ou condition externe.

## 7. Workflow et versionnement

`DRAFT → SUBMITTED → VALIDATED → PUBLISHED`, avec retour/rejet motivé vers `DRAFT`.

| Transition | Commande | Règle |
|---|---|---|
| Création | `POST /projects/{id}/logframes` | une seule version non publiée par projet |
| Modification | `PATCH`, résultats, hypothèses, liens | uniquement en `DRAFT` |
| Soumission | `POST /logframes/{id}/submit` | contrôles de cohérence complets |
| Validation | `POST /logframes/{id}/validate` | `SUBMITTED` uniquement ; le soumissionnaire ne peut pas valider son propre cadre |
| Retour / rejet | `POST /logframes/{id}/return` / `reject` | `SUBMITTED` uniquement ; motif obligatoire ; retour en `DRAFT` |
| Publication | `POST /logframes/{id}/publish` | `VALIDATED` uniquement ; re-contrôle final ; version figée |
| Nouvelle version | `POST /logframes/{id}/versions` | copie d’une version `PUBLISHED` ; nouveau `version_number` en `DRAFT` |

Une version `PUBLISHED` est immuable : toute modification renvoie `409 CONFLICT`. Les versions antérieures restent consultables via `GET /logframes/{id}/versions` et chaque version garde son détail.

## 8. Endpoints

| Méthode | Endpoint | Droit | Fonction |
|---:|---|---|---|
| GET | `/api/v1/projects/{projectId}/logframes` | `logframe:read` | Lister les versions du projet |
| POST | `/api/v1/projects/{projectId}/logframes` | `logframe:create` | Créer une version brouillon (théorie du changement incluse) |
| GET | `/api/v1/logframes/{logframeId}` | `logframe:read` | Détail complet + arbre des résultats |
| PATCH | `/api/v1/logframes/{logframeId}` | `logframe:update` | Modifier le brouillon |
| POST | `/api/v1/logframes/{logframeId}/results` | `logframe:update` | Ajouter un résultat (liens inclus) |
| GET | `/api/v1/results/{resultId}` | `logframe:read` | Détail d’un résultat |
| PATCH | `/api/v1/results/{resultId}` | `logframe:update` | Modifier un résultat |
| DELETE | `/api/v1/results/{resultId}` | `logframe:update` | Supprimer un résultat sans enfants |
| POST | `/api/v1/results/{resultId}/activities` | `logframe:update` | Lier des activités M1 |
| DELETE | `/api/v1/results/{resultId}/activities/{activityId}` | `logframe:update` | Délier une activité |
| POST | `/api/v1/results/{resultId}/objectives` | `logframe:update` | Lier des objectifs M1 |
| DELETE | `/api/v1/results/{resultId}/objectives/{objectiveId}` | `logframe:update` | Délier un objectif |
| POST | `/api/v1/results/{resultId}/indicators` | `logframe:update` | Lier des indicateurs M3 |
| DELETE | `/api/v1/results/{resultId}/indicators/{indicatorId}` | `logframe:update` | Délier un indicateur |
| POST | `/api/v1/results/{resultId}/risks` | `logframe:update` | Lier des risques M9 |
| DELETE | `/api/v1/results/{resultId}/risks/{riskId}` | `logframe:update` | Délier un risque |
| POST | `/api/v1/results/{resultId}/assumptions` | `logframe:update` | Ajouter hypothèse / condition externe |
| GET | `/api/v1/results/{resultId}/assumptions` | `logframe:read` | Lister les hypothèses |
| DELETE | `/api/v1/results/{resultId}/assumptions/{assumptionId}` | `logframe:update` | Supprimer une hypothèse |
| PATCH | `/api/v1/assumptions/{id}` | `logframe:update` | Modifier une hypothèse |
| DELETE | `/api/v1/assumptions/{id}` | `logframe:update` | Supprimer une hypothèse |
| GET | `/api/v1/logframes/{logframeId}/diagram` | `logframe:read` | Données du diagramme |
| GET | `/api/v1/logframes/{logframeId}/theory-of-change` | `logframe:read` | Théorie du changement structurée |
| POST | `/api/v1/logframes/{logframeId}/submit` | `logframe:submit` | Soumettre |
| POST | `/api/v1/logframes/{logframeId}/validate` | `logframe:validate` | Valider |
| POST | `/api/v1/logframes/{logframeId}/return` | `logframe:validate` | Retourner pour correction (motif) |
| POST | `/api/v1/logframes/{logframeId}/reject` | `logframe:validate` | Rejeter (motif) |
| POST | `/api/v1/logframes/{logframeId}/publish` | `logframe:publish` | Publier et figer |
| POST | `/api/v1/logframes/{logframeId}/versions` | `logframe:create` | Créer une nouvelle version par copie |
| GET | `/api/v1/logframes/{logframeId}/versions` | `logframe:read` | Lister les versions |
| GET | `/api/v1/logframes/{logframeId}/history` | `logframe:read` | Historique des événements |
| GET | `/api/v1/logframes/{logframeId}/export` | `logframe:read` | Export (`json` livré ; `pdf`/`xlsx` stub 400) |

## 9. Modèle de données

- `logframes` : id, project_id, version_number, status (`DRAFT`/`SUBMITTED`/`VALIDATED`/`PUBLISHED`), title, description, problem_statement, causes, expected_changes, result_chain, external_conditions, created_by, submitted_at/by, validated_at/by, published_at/by, source_logframe_id, created_at, updated_at.
- `logframe_results` : id, logframe_id, parent_result_id, level, code, title, description, sort_order, manager_id, start_date, end_date, status, verification_sources, created_at, updated_at.
- `logframe_result_activities` : result_id, activity_id (FK M1).
- `logframe_result_objectives` : result_id, objective_id (FK M1).
- `logframe_result_indicators` : result_id, indicator_id (UUID M3, pas de FK dure).
- `logframe_result_risks` : result_id, risk_id (UUID M9, pas de FK dure).
- `logframe_assumptions` : id, result_id, description, assumption_type, likelihood, impact_level, monitoring_plan, created_at, updated_at.
- `logframe_history` : id, logframe_id, result_id, action, status_from, status_to, actor_id, comment, occurred_at (append-only).

## 10. Permissions

| Permission | Usage | Rôles seedés |
|---|---|---|
| `logframe:read` | lecture, diagramme, théorie, versions, historique, export | SE, CP, DIR, COORD |
| `logframe:create` | création version brouillon et nouvelle version | SE |
| `logframe:update` | modification brouillon, résultats, hypothèses, liens | SE |
| `logframe:submit` | soumission | SE, CP |
| `logframe:validate` | validation, retour, rejet | SE, DIR, COORD |
| `logframe:publish` | publication | SE, DIR, COORD |

> ADMIN est strictement technique depuis V52 : il ne porte aucune permission métier `logframe:*`.

## 11. Décisions

| ID | Point | Décision retenue |
|---|---|---|
| M2-V01 | Versionnement | `version_number` par projet ; publication figée ; nouvelle version par copie depuis une version publiée |
| M2-V02 | Liens indicateurs M3 | table de lien avec UUID, sans FK dure |
| M2-V03 | Liens risques M9 | table de lien avec UUID, sans FK dure |
| M2-V04 | Export PDF/XLSX | endpoint présent ; export JSON livré, PDF/XLSX stub 400 documenté |
| M2-V05 | Publication | permission `logframe:publish` ; version publiée immuable |
| M2-V06 | Théorie du changement | champs TEXT sur `logframes` + hypothèses typées, sans table supplémentaire |
| M2-V07 | Objectifs M1 | association par table dédiée avec FK dure |
| M2-V08 | Historique | table `logframe_history` append-only |
| M2-V09 | Séparation des tâches | le soumissionnaire ne peut pas valider son propre cadre |

## 12. Lots

| Lot | Contenu | Statut |
|---|---|---|
| M2-E0 | Cadrage, ADR, SUIVI | TERMINÉ |
| M2-E1 | Migrations V18/V19, entités, repos, permissions | TERMINÉ |
| M2-E2 | CRUD cadres/résultats/hypothèses, liens, workflow, versions | TERMINÉ |
| M2-E3 | Théorie du changement, historique, objectifs, durcissement, tests, recette | TERMINÉ |
| M2-E4 | Finalisation V54 : workflow complet, résultats enrichis, historique, théorie du changement | TERMINÉ |

## 13. DoD

- Compile et tests verts (`mvnw verify`).
- RBAC + périmètre projet + audit sur toutes les opérations.
- OpenAPI N-09 régénéré.
- Cadrage, ADR-0016, recette et SUIVI alignés dans le même commit.
