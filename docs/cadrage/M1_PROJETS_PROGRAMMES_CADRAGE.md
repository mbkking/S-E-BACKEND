<!-- Document M1_PROJETS_PROGRAMMES_CADRAGE.md : cadrage du Module 1 Projets et programmes. -->
# Cadrage — Module 1 (M1) Projets et programmes

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M1 — Projets et programmes |
| Branche | `m1-projets-et-programmes` |
| Statut | EN_COURS (E0 cadrage) |
| Date | 2026-12-02 |
| Sources | `Catalogue_API.pdf` §2 p.8-11, p.38, p.43 ; `Cahier_des_charges.pdf` BF-M1-01..10, RG-01..05, RG-30..32 ; ADR Module 0 |
| Dépendance | Module 0 chap. 0+1 TESTÉ avec résidus acceptés (SUIVI 2026-12-01) |

## 2. Objectif

Mettre en place le portefeuille projets : création/consultation/modification, workflow de statut, zones, équipe, composantes/sous-composantes/activités, objectifs, calendrier, résumé, historique/versioning, avec RBAC + périmètre + audit.

## 3. Périmètre fonctionnel

### 3.1 Inclus (M1)

- Fiche projet : code, nom, description, bailleur, budget, devise, dates, zones, objectifs, responsables.
- Workflow statut par commandes dédiées : submit, approve, suspend (motif), resume, close.
- Zones projet (PUT remplace l'ensemble autorisé).
- Équipe projet (affecter/retirer/historiser).
- Structure : composantes, sous-composantes, activités, affectations activité.
- Calendrier/jalons.
- Objectifs généraux/spécifiques.
- Résumé projet.
- Historique/versions.
- Audit des actions sensibles.

### 3.2 Hors périmètre immédiat (à confirmer)

- Cadre logique M2, indicateurs/réalisations M3, exécution détaillée M5, bénéficiaires M8, risques M9, documents M10.
- CRUD bailleurs/partenaires complet si le catalogue le place hors §2 (À VALIDER : endpoints dédiés absents du §2).
- Partage bailleur/partenaire RG-31 complet (nécessite modèle de partage explicite).

## 4. Règles métier

| Réf. | Règle | Implémentation cible |
|---|---|---|
| BF-M1-01 | Création projet avec champs requis | DTO + validation + service |
| BF-M1-02 | Modification/consultation selon droits/statut | RBAC + ScopeGuard + règles statut |
| BF-M1-03 | Gérer bailleurs/partenaires | À VALIDER : CRUD dédié ou références |
| BF-M1-04 | Gérer référentiels géo | Réutiliser Module 0 referentials read-only ; M1 affecte zones |
| BF-M1-05 | Composantes/sous-composantes/activités | Entités hiérarchiques + contraintes FK |
| BF-M1-06 | Objectifs généraux/spécifiques | Entité ProjectObjective |
| BF-M1-07 | Affecter responsables/équipes | Assignments historisés |
| BF-M1-08 | Calendrier/échéances/cibles | Modèle calendrier/jalons |
| BF-M1-09 | Statuts projet RG-01 | Enum + machine de transition |
| BF-M1-10 | Clôture après contrôles/archivage | SHOULD ; contrôles à préciser |
| RG-01 | Statuts `EN_PREPARATION,SOUMIS,APPROUVE,EN_COURS,SUSPENDU,CLOTURE` | Enum + commandes |
| RG-02 | Code projet unique ONG, non réutilisable après clôture | Contrainte unique + règle métier |
| RG-03 | SOUMIS exige champs obligatoires, objectifs, budget, dates, bailleur | Validation submit |
| RG-04 | date fin >= date démarrage | Validation DTO/service/DB |
| RG-05 | Hiérarchie composante/sous-composante/activité | FK + contraintes |
| RG-30 | Actions sensibles journalisées | AuditService |
| RG-31 | Bailleur voit ressources explicitement partagées | À VALIDER modèle partage |

## 5. Endpoints Catalogue §2 (cible)

| Méthode | Endpoint | Fonction | Droits indicatifs | Priorité |
|---:|---|---|---|---|
| GET | `/projects` | Liste/recherche | CP/COORD/DIR | MUST |
| POST | `/projects` | Créer projet | CP/COORD | MUST |
| GET | `/projects/{projectId}` | Détail + version | Périmètre projet | MUST |
| PATCH | `/projects/{projectId}` | Modifier champs autorisés | CP/COORD | MUST |
| GET | `/projects/{projectId}/history` | Versions/événements | Périmètre projet | MUST |
| POST | `/projects/{projectId}/submit` | Soumettre | CP | MUST |
| POST | `/projects/{projectId}/approve` | Approuver | DIR/délégation | MUST |
| POST | `/projects/{projectId}/suspend` | Suspendre (motif) | DIR/COORD autorisé | MUST |
| POST | `/projects/{projectId}/resume` | Reprendre | DIR/COORD autorisé | MUST |
| POST | `/projects/{projectId}/close` | Clôturer | DIR/CP autorisé | SHOULD/MUST à valider |
| GET | `/projects/{projectId}/zones` | Zones affectées | Périmètre projet | MUST |
| PUT | `/projects/{projectId}/zones` | Remplacer zones | CP/COORD | MUST |
| GET | `/projects/{projectId}/team` | Équipe affectée | Périmètre projet | MUST |
| POST | `/projects/{projectId}/team` | Affecter membre | CP/COORD | MUST |
| DELETE | `/projects/{projectId}/team/{assignmentId}` | Retirer/historiser | CP/COORD | MUST |
| GET | `/projects/{projectId}/components` | Liste composantes | Périmètre projet | MUST |
| POST | `/projects/{projectId}/components` | Créer composante | CP | MUST |
| PATCH | `/components/{componentId}` | Modifier composante | CP | MUST |
| POST | `/components/{componentId}/subcomponents` | Créer sous-composante | CP | MUST |
| GET | `/components/{componentId}/subcomponents` | Lister sous-composantes | Périmètre projet | MUST |
| PATCH | `/subcomponents/{id}` | Modifier sous-composante | CP | MUST |
| GET | `/projects/{projectId}/activities` | Lister activités | Périmètre projet | MUST |
| POST | `/activities` | Créer activité | CP | MUST |
| GET | `/activities/{activityId}` | Détail activité | Périmètre projet | MUST |
| PATCH | `/activities/{activityId}` | Modifier activité | CP | MUST |
| POST | `/activities/{activityId}/assignments` | Affecter activité | CP/SUP | MUST |
| GET | `/activities/{activityId}/assignments` | Lister affectations | Périmètre projet | MUST |
| DELETE | `/activities/{activityId}/assignments/{id}` | Clore affectation | CP/SUP | MUST |
| PUT | `/projects/{projectId}/calendar` | Enregistrer calendrier | CP | MUST |
| GET | `/projects/{projectId}/calendar` | Consulter calendrier | Périmètre projet | MUST |
| GET | `/projects/{projectId}/objectives` | Lister objectifs | Périmètre projet | MUST |
| POST | `/projects/{projectId}/objectives` | Créer objectif | CP/SE | MUST |
| PATCH | `/objectives/{objectiveId}` | Modifier objectif | CP/SE | MUST |
| GET | `/projects/{projectId}/summary` | Résumé projet | Périmètre projet | MUST/SHOULD selon données M3 |

## 6. Modèle de données cible (brouillon)

Entités Catalogue : `Project`, `Donor`, `Partner`, `ProjectZone`, `ProjectObjective`, `Component`, `Subcomponent`, `Activity`, `Assignment`, `ProjectVersion`.

### 6.1 Point critique : alignement avec V3

Module 0 a créé `projects` (V3) comme ancre de périmètre (`id, organization_id, code, name, active, version`). M1 nécessite un modèle projet riche. **À VALIDER** :
- Option A : étendre `projects` par nouvelles colonnes/tables M1 (migration additive, conserve FK existantes `user_role_assignments.project_id`).
- Option B : nouvelle table métier + vue/compatibilité. Option A est préférée si compatible.

### 6.2 Tables probables (brouillon)

- `donors`, `partners` (ou références simples) — À VALIDER.
- extension `projects` : description, donor_id, budget, currency, start_date, end_date, status, direct_households_target, manager_id, submitted_at, approved_at, suspended_at, closed_at, etc.
- `project_versions` ou historique JSONB/audit structuré — À VALIDER.
- `project_zones` (project_id, region_id/department_id/commune_id/village_id, contrainte zone unique).
- `project_team_assignments` (user, role/profil projet, zone, dates, historisé).
- `project_objectives` (type GENERAL/SPECIFIC, texte).
- `project_components`, `project_subcomponents`.
- `project_activities` (sous-composante, dates, quantité, responsable, statut).
- `project_activity_assignments`.
- `project_calendar_items` / jalons.

## 7. Permissions M1 (brouillon, À VALIDER)

Préfixe proposé : `project:*` (aligné Catalogue/Module 0 style).

| Permission | Usage |
|---|---|
| `project:read` | Lecture projets dans périmètre |
| `project:create` | Création projet |
| `project:update` | Modification projet/champs autorisés |
| `project:submit` | Soumission |
| `project:approve` | Approbation |
| `project:suspend` | Suspension/reprise |
| `project:close` | Clôture |
| `project:manage_team` | Équipe/affectations |
| `project:manage_structure` | Composantes/sous-composantes/activités/calendrier/objectifs |

Mapping rôles indicatif (à valider avec matrice métier) : `ADMIN` technique hors métier nominatif ; `DIR` approve/suspend/resume/close selon délégation ; `COORD/CP` gestion ; `SE` objectifs/lecture ; `SUP` affectations activité.

## 8. Plan de livraison

| Lot | Contenu | Critères |
|---|---|---|
| M1-E0 | Cadrage, ADR alignement V3, permissions, modèle DB cible, validation utilisateur | Doc validée |
| M1-E1 | Migrations + entités + repositories + seeds permissions M1 | Flyway OK, tests intégration |
| M1-E2 | CRUD projet + workflow statut + historique | Endpoints projet testés, audit, OpenAPI |
| M1-E3 | Zones, équipe, composantes, sous-composantes, activités, affectations | Endpoints structure testés |
| M1-E4 | Calendrier, objectifs, summary, durcissement, OpenAPI complet, SUIVI | M1 TESTÉ |

## 9. Risques / points à valider

| ID | Point | Statut |
|---|---|---|
| M1-V01 | Alignement table `projects` V3 avec modèle M1 riche | À VALIDER |
| M1-V02 | Modèle Donor/Partner (CRUD dédié ou simple référence) | À VALIDER |
| M1-V03 | Mapping permissions/rôles exact M1 | À VALIDER |
| M1-V04 | Règles de clôture BF-M1-10 (contrôles bloquants) | À VALIDER |
| M1-V05 | Contenu `summary` tant que M3 absent | À VALIDER |
| M1-V06 | Modèle historique/version projet (table dédiée vs audit/events) | À VALIDER |
| M1-V07 | Contrat exact `POST /activities` (racine) et rattachement sous-composante | À VALIDER |
| M1-V08 | RG-31 partage bailleur/partenaire | À VALIDER (probablement hors M1-E2) |

## 10. Definition of Done (lot)

- Code compilé, tests pertinents verts.
- Aucun endpoint sans OpenAPI (N-09).
- Audit des actions sensibles.
- Contrôles droits + périmètre.
- SUIVI_AVANCEMENT.md mis à jour dans le même commit.
