<!-- Document M2_CADRE_LOGIQUE_CADRAGE.md : cadrage du Module 2 Cadre logique et théorie du changement. -->
# Cadrage — Module 2 (M2) Cadre logique et théorie du changement

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M2 — Cadre logique et théorie du changement |
| Branche | `m2-cadre-logique-theorie-du-changement` |
| Statut | EN_COURS (E0 cadrage) |
| Date | 2026-12-02 |
| Sources | `Catalogue_API.pdf` §3 p.12-13 ; `Cahier_des_charges.pdf` BF-M2-01..05, §7.2.2, §7.5.2, §7.3.3, §18.4 |
| Dépendances | M1 TESTÉ (projets/activités) ; M3 indicateurs (lien futur) ; M9 risques (lien futur) |

## 2. Objectif

Formaliser la logique d’intervention par projet : versions de cadre logique, résultats (IMPACT/EFFET/PRODUIT), liens activités/indicateurs, hypothèses, risques, validation/publication, historique, export.

## 3. Règles métier

| Réf. | Règle | Implémentation cible |
|---|---|---|
| BF-M2-01 | Cadre logique versionné par projet | table logframes, version, statut brouillon/publié |
| BF-M2-02 | Définir impact/effets/produits et rattacher activités | results + result_activities |
| BF-M2-03 | Associer indicateurs, sources, hypothèses, risques | liens + assumptions + risk refs |
| BF-M2-04 | Visualiser théorie du changement | endpoint diagram données structurées (SHOULD) |
| BF-M2-05 | Valider/exporter PDF/Excel | validate/publish + export (export peut être stub initial) |
| Catalogue | Version publiée non écrasée | immutabilité logique: brouillon modifiable, publié figé |
| Catalogue | Niveaux résultats: IMPACT,EFFET,PRODUIT ; activité distincte | enum niveau, activité liée via M1 activity |
| Catalogue | Publication/validation crée version immuable traçable | commande publish, history/version |

## 4. Endpoints Catalogue §3 (cible)

| Méthode | Endpoint | Fonction | Droits indicatifs |
|---:|---|---|---|
| GET | /projects/{projectId}/logframes | Lister versions cadre logique | SE/CP |
| POST | /projects/{projectId}/logframes | Créer version brouillon | SE |
| GET | /logframes/{logframeId} | Détail + arbre résultats | Périmètre projet |
| PATCH | /logframes/{logframeId} | Modifier brouillon | SE |
| POST | /logframes/{logframeId}/results | Ajouter impact/effet/produit | SE |
| PATCH | /results/{resultId} | Modifier résultat non publié | SE |
| DELETE | /results/{resultId} | Retirer résultat brouillon | SE |
| POST | /results/{resultId}/activities | Lier activités opérationnelles | SE/CP |
| POST | /results/{resultId}/indicators | Lier indicateur existant/créer lien | SE |
| POST | /results/{resultId}/assumptions | Ajouter hypothèse | SE |
| GET | /results/{resultId}/assumptions | Lister hypothèses | SE/CP |
| PATCH | /assumptions/{id} | Modifier hypothèse | SE |
| POST | /results/{resultId}/risks | Lier risque | SE/CP |
| GET | /logframes/{logframeId}/diagram | Données structurées visualisation | SE/CP |
| POST | /logframes/{logframeId}/validate | Contrôle cohérence avant publication | SE habilité |
| POST | /logframes/{logframeId}/publish | Publier et figer version | SE/approbateur |
| GET | /logframes/{logframeId}/versions | Historique versions | SE/CP |
| GET | /logframes/{logframeId}/export | format=pdf|xlsx | SE/CP |

## 5. Modèle de données (brouillon)

- `logframes` : id, project_id, version_number, status (DRAFT/PUBLISHED/ARCHIVED?), title, description, created_by, published_at, published_by, created_at, updated_at.
- `logframe_results` : id, logframe_id, parent_result_id, level (IMPACT/EFFET/PRODUIT), code, title, description, sort_order.
- `logframe_result_activities` : result_id, activity_id (FK M1 project_activities).
- `logframe_result_indicators` : result_id, indicator_id (UUID, FK M3 future; pas de FK dure maintenant).
- `logframe_assumptions` : id, result_id, description, likelihood, impact, monitoring_plan.
- `logframe_result_risks` : result_id, risk_id (UUID, FK M9 future; pas de FK dure maintenant).
- `logframe_versions`/historique : versionnement par logframe parent ou par version_number + snapshot; À VALIDER.

## 6. Permissions (brouillon)

| Permission | Usage |
|---|---|
| logframe:read | lecture logframes/diagram/versions/export |
| logframe:create | création brouillon |
| logframe:update | modification brouillon/résultats/hypothèses |
| logframe:validate | validation cohérence |
| logframe:publish | publication/version figée |

Mapping indicatif : SE/CP/COORD/DIR lecture; SE création/update/validate; SE/approbateur publish. À valider.

## 7. Décisions initiales (à valider)

| ID | Point | Défaut proposé |
|---|---|---|
| M2-V01 | Modèle versioning | version_number par projet + statut DRAFT/PUBLISHED; publication fige et crée nouvelle version par copie (À VALIDER) |
| M2-V02 | Liens indicateurs M3 | table de lien avec UUID sans FK dure vers module futur |
| M2-V03 | Liens risques M9 | table de lien avec UUID sans FK dure vers module futur |
| M2-V04 | Export PDF/XLSX | endpoint présent, implémentation stub 501 ou export simple JSON/CSV initial (À VALIDER) |
| M2-V05 | Approbateur publication | permission `logframe:publish` (SE/COORD/DIR selon mapping) |

## 8. Lots

| Lot | Contenu |
|---|---|
| M2-E0 | Cadrage, ADR, SUIVI |
| M2-E1 | Migrations, entités, repos, permissions |
| M2-E2 | CRUD logframes/résultats/hypothèses, validation/publication, versions |
| M2-E3 | Liens activités/indicateurs/risques, diagram, export, tests, recette |

## 9. DoD

- Compile/test/doc OK.
- RBAC + périmètre projet + audit.
- OpenAPI N-09.
- SUIVI mis à jour dans le même commit.
