<!-- Document M1_PROJETS_PROGRAMMES_CADRAGE.md : cadrage du Module 1 Projets et programmes. -->
# Cadrage — Module 1 (M1) Projets et programmes

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M1 — Projets et programmes |
| Branche | `m1-projets-et-programmes` |
| Statut | TESTÉ — finalisation M1 (V53) appliquée le 2026-12-05 |
| Date | 2026-12-02 (cadrage) ; 2026-12-05 (finalisation) |
| Sources | `Catalogue_API.pdf` §2 p.8-11, p.38, p.43 ; `Cahier_des_charges.pdf` BF-M1-01..10, RG-01..05, RG-30..32 ; ADR Module 0 |
| Dépendance | Module 0 chap. 0+1 TESTÉ avec résidus acceptés (SUIVI 2026-12-01) |

## 2. Objectif

Mettre en place le portefeuille projets : création/consultation/modification, workflow de statut, zones, équipe, composantes/sous-composantes/activités, objectifs, calendrier, résumé, historique/versioning, avec RBAC + périmètre + audit.

## 3. Périmètre fonctionnel

### 3.1 Inclus (M1)

- Fiche projet : code unique, intitulé, description, organisation, bailleur, budget, devise, dates, objectif général, objectifs spécifiques, zones, responsable, équipe, cible bénéficiaires, statut, historique, documents.
- Distinction des champs obligatoires : brouillon incomplet autorisé, soumission et approbation contrôlées (RG-03).
- Bailleurs : CRUD complet (code, nom, type, pays, adresse, contact, email, téléphone, informations institutionnelles, statut, archivage/restauration), unicité et relation projets.
- Partenaires : CRUD complet typé (`IMPLEMENTATION`, `INSTITUTIONAL`, `OTHER`) et liens projet ; le bailleur financier reste porté par `Donor`.
- Workflow statut par commandes dédiées : submit, approve, start, return (retour correction), reject, suspend (motif), resume, close.
- Zones projet multi-niveaux (région → département → commune → village) : stockage du niveau le plus profond, contrôle de cohérence de la chaîne d'ancêtres, déduplication, filtres de liste.
- Équipe projet et responsables d'activités (affecter/retirer/historiser) dans le périmètre autorisé et l'organisation du projet.
- Structure : composantes, sous-composantes, activités, affectations activité.
- Calendrier/jalons.
- Objectifs généraux/spécifiques.
- Résumé projet.
- Historique/versions et audit des actions sensibles.

### 3.2 Hors périmètre immédiat (à confirmer)

- Cadre logique M2, indicateurs/réalisations M3, exécution détaillée M5, bénéficiaires M8, risques M9, documents M10 (l'endpoint de liste documentaire projet est toutefois exposé en lecture via M10).
- Partage bailleur/partenaire RG-31 complet (nécessite modèle de partage explicite) — hors M1.

## 4. Règles métier

| Réf. | Règle | Implémentation cible |
|---|---|---|
| BF-M1-01 | Création projet avec champs requis | DTO + validation + service |
| BF-M1-02 | Modification/consultation selon droits/statut | RBAC + ScopeGuard + règles statut |
| BF-M1-03 | Gérer bailleurs/partenaires | **Résolu** : `Donor` (bailleur financier) et `Partner` (mise en œuvre/institutionnel/autre) en CRUD dédié |
| BF-M1-04 | Gérer référentiels géo | Réutiliser Module 0 referentials read-only ; M1 affecte zones |
| BF-M1-05 | Composantes/sous-composantes/activités | Entités hiérarchiques + contraintes FK |
| BF-M1-06 | Objectifs généraux/spécifiques | Entité `ProjectObjective` + `projects.general_objective` |
| BF-M1-07 | Affecter responsables/équipes | Assignments historisés, utilisateur et zone contrôlés dans le périmètre projet |
| BF-M1-08 | Calendrier/échéances/cibles | Modèle calendrier/jalons |
| BF-M1-09 | Statuts projet RG-01 | Enum + machine de transition + permissions par commande |
| BF-M1-10 | Clôture après contrôles/archivage | **Arbitré** : clôture depuis un statut engagé, non déjà clôturé ; note de clôture |
| RG-01 | Statuts `EN_PREPARATION,SOUMIS,APPROUVE,EN_COURS,SUSPENDU,CLOTURE` | Enum + commandes (`REJETE` non ajouté : retour/rejet reviennent en `EN_PREPARATION` avec historique distinct) |
| RG-02 | Code projet unique ONG, non réutilisable après clôture | Contrainte unique + règle métier |
| RG-03 | SOUMIS exige champs obligatoires, objectifs, budget, dates, bailleur | Validation submit renforcée (+ devise, objectif général, au moins une zone) |
| RG-04 | date fin >= date démarrage | Validation DTO/service/DB |
| RG-05 | Hiérarchie composante/sous-composante/activité | FK + contraintes |
| RG-30 | Actions sensibles journalisées | AuditService |
| RG-31 | Bailleur voit ressources explicitement partagées | À VALIDER modèle partage |

## 5. Endpoints M1 (livrés)

| Méthode | Endpoint | Fonction | Droits | Priorité |
|---:|---|---|---|---|
| GET | `/projects` | Liste/recherche/filtres (statut, bailleur, responsable, zone, dates) | `project:read` | MUST |
| POST | `/projects` | Créer projet (brouillon tolérant) | `project:create` | MUST |
| GET | `/projects/{projectId}` | Détail + version | `project:read` | MUST |
| PATCH | `/projects/{projectId}` | Modifier la fiche (uniquement `EN_PREPARATION`) | `project:update` | MUST |
| GET | `/projects/{projectId}/history` | Versions/événements | `project:read` | MUST |
| POST | `/projects/{projectId}/submit` | Soumettre (RG-03) | `project:submit` | MUST |
| POST | `/projects/{projectId}/approve` | Approuver | `project:approve` | MUST |
| POST | `/projects/{projectId}/start` | Démarrer (`APPROUVE` → `EN_COURS`) | `project:start` | MUST |
| POST | `/projects/{projectId}/return` | Retour pour correction (motif requis) | `project:return` | MUST |
| POST | `/projects/{projectId}/reject` | Rejeter (motif requis) | `project:reject` | MUST |
| POST | `/projects/{projectId}/suspend` | Suspendre (motif) | `project:suspend` | MUST |
| POST | `/projects/{projectId}/resume` | Reprendre | `project:suspend` | MUST |
| POST | `/projects/{projectId}/close` | Clôturer | `project:close` | MUST |
| GET | `/projects/{projectId}/zones` | Zones affectées | `project:read` | MUST |
| PUT | `/projects/{projectId}/zones` | Remplacer les zones (multi-niveaux) | `project:update` | MUST |
| GET | `/projects/{projectId}/team` | Équipe affectée | `project:read` | MUST |
| POST | `/projects/{projectId}/team` | Affecter membre | `project:manage_team` | MUST |
| DELETE | `/projects/{projectId}/team/{assignmentId}` | Retirer/historiser | `project:manage_team` | MUST |
| GET | `/projects/{projectId}/components` | Liste composantes | `project:read` | MUST |
| POST | `/projects/{projectId}/components` | Créer composante | `project:manage_structure` | MUST |
| PATCH | `/components/{componentId}` | Modifier composante | `project:manage_structure` | MUST |
| POST | `/components/{componentId}/subcomponents` | Créer sous-composante | `project:manage_structure` | MUST |
| GET | `/components/{componentId}/subcomponents` | Lister sous-composantes | `project:read` | MUST |
| PATCH | `/subcomponents/{id}` | Modifier sous-composante | `project:manage_structure` | MUST |
| GET | `/projects/{projectId}/activities` | Lister activités | `project:read` | MUST |
| POST | `/activities` | Créer activité | `project:manage_structure` | MUST |
| GET | `/activities/{activityId}` | Détail activité | `project:read` | MUST |
| PATCH | `/activities/{activityId}` | Modifier activité | `project:manage_structure` | MUST |
| POST | `/activities/{activityId}/assignments` | Affecter activité | `project:manage_team` | MUST |
| GET | `/activities/{activityId}/assignments` | Lister affectations | `project:read` | MUST |
| DELETE | `/activities/{activityId}/assignments/{id}` | Clore affectation | `project:manage_team` | MUST |
| PUT | `/projects/{projectId}/calendar` | Enregistrer calendrier | `project:manage_structure` | MUST |
| GET | `/projects/{projectId}/calendar` | Consulter calendrier | `project:read` | MUST |
| GET | `/projects/{projectId}/objectives` | Lister objectifs | `project:read` | MUST |
| POST | `/projects/{projectId}/objectives` | Créer objectif | `project:manage_structure` | MUST |
| PATCH | `/objectives/{objectiveId}` | Modifier objectif | `project:manage_structure` | MUST |
| GET | `/projects/{projectId}/summary` | Résumé projet | `project:read` | MUST |
| GET | `/projects/{projectId}/documents` | Documents du projet (M10) | `document:read` | SHOULD |
| GET | `/donors` | Liste/recherche/filtres bailleurs | `project:read` | MUST |
| POST | `/donors` | Créer un bailleur | `project:update` | MUST |
| GET | `/donors/{donorId}` | Détail bailleur | `project:read` | MUST |
| PATCH | `/donors/{donorId}` | Modifier un bailleur | `project:update` | MUST |
| POST | `/donors/{donorId}/archive` | Archiver (bloqué si projets non clôturés) | `project:update` | MUST |
| POST | `/donors/{donorId}/restore` | Restaurer | `project:update` | MUST |
| GET | `/partners` | Liste paginée/recherche/filtres | `project:read` | MUST |
| POST | `/partners` | Créer un partenaire | `project:update` | MUST |
| GET | `/partners/{partnerId}` | Détail partenaire | `project:read` | MUST |
| PATCH | `/partners/{partnerId}` | Modifier un partenaire | `project:update` | MUST |
| POST | `/partners/{partnerId}/archive` | Archiver (bloqué si liens actifs) | `project:update` | MUST |
| POST | `/partners/{partnerId}/restore` | Restaurer | `project:update` | MUST |
| GET | `/projects/{projectId}/partners` | Partenaires du projet | `project:read` | MUST |
| PUT | `/projects/{projectId}/partners` | Remplacer les liens | `project:update` | MUST |
| POST | `/projects/{projectId}/partners` | Ajouter un lien | `project:update` | MUST |
| DELETE | `/projects/{projectId}/partners/{partnerId}` | Retirer un lien | `project:update` | MUST |

## 6. Modèle de données cible (brouillon)

Entités Catalogue : `Project`, `Donor`, `Partner`, `ProjectZone`, `ProjectObjective`, `Component`, `Subcomponent`, `Activity`, `Assignment`, `ProjectVersion`.

### 6.1 Point critique : alignement avec V3

Module 0 a créé `projects` (V3) comme ancre de périmètre (`id, organization_id, code, name, active, version`). M1 nécessite un modèle projet riche. **Tranché** : Option A — extension additive de `projects` et tables M1 dédiées (V15/V16 puis compléments V53), conservation des FK existantes (`user_role_assignments.project_id`).

### 6.2 Tables (état final)

- `donors` : code unique par organisation, nom, type (`DonorType`), pays, adresse, contacts, informations institutionnelles, actif/archivage, version.
- `partners` : code unique par organisation, nom, type (`PartnerType`: `IMPLEMENTATION`, `INSTITUTIONAL`, `OTHER`), coordonnées, notes, actif/archivage, version.
- extension `projects` : description, `donor_id`, budget, devise, dates, statut, `general_objective`, `beneficiaries_target`, `direct_households_target`, `manager_id`, `created_by`, `started_at`, dates de workflow, motif de suspension, note de clôture, etc.
- `project_history` : historique des transitions et événements sensibles.
- `project_zones` : un seul niveau stocké (le plus profond), contrôle de chaîne applicatif, unicité par projet/niveau.
- `project_team_assignments` : utilisateur, libellé de rôle, zone du projet, dates, actif.
- `project_objectives` : type `GENERAL`/`SPECIFIC`, texte, ordre.
- `project_components`, `project_subcomponents`, `project_activities`, `project_activity_assignments`.
- `project_calendar_items` / jalons.
- `project_partners` : liens projet-partenaire typés.
- permissions V53 : `project:start`, `project:return`, `project:reject`.

## 7. Permissions M1 (état final)

Préfixe : `project:*`. Les bailleurs et partenaires réutilisent `project:read`/`project:update` (pas de préfixe dédié).

| Permission | Usage |
|---|---|
| `project:read` | Lecture projets, bailleurs, partenaires dans le périmètre |
| `project:create` | Création projet |
| `project:update` | Modification fiche projet, bailleurs, partenaires et liens |
| `project:submit` | Soumission |
| `project:approve` | Approbation |
| `project:start` | Démarrage (V53) |
| `project:return` | Retour pour correction (V53) |
| `project:reject` | Rejet (V53) |
| `project:suspend` | Suspension/reprise |
| `project:close` | Clôture |
| `project:manage_team` | Équipe/affectations |
| `project:manage_structure` | Composantes/sous-composantes/activités/calendrier/objectifs |

Mapping rôles appliqué : `DIR/COORD/CP` pour `start`, `DIR/COORD` pour `return`/`reject` ; ADMIN reste technique (pas d'accès métier).

## 8. Plan de livraison

| Lot | Contenu | Critères |
|---|---|---|
| M1-E0 | Cadrage, ADR alignement V3, permissions, modèle DB cible, validation utilisateur | Doc validée |
| M1-E1 | Migrations + entités + repositories + seeds permissions M1 | Flyway OK, tests intégration |
| M1-E2 | CRUD projet + workflow statut + historique | Endpoints projet testés, audit, OpenAPI |
| M1-E3 | Zones, équipe, composantes, sous-composantes, activités, affectations | Endpoints structure testés |
| M1-E4 | Calendrier, objectifs, summary, durcissement, OpenAPI complet, SUIVI | M1 TESTÉ |
| M1-E5 | Finalisation (V53) : bailleurs/partenaires complets, workflow start/return/reject, zones hiérarchiques, champs projet, tests | M1 TESTÉ — 315 tests verts |

## 9. Risques / points à valider — état final

| ID | Point | Statut |
|---|---|---|
| M1-V01 | Alignement table `projects` V3 avec modèle M1 riche | **Tranché** : Option A additive (V15/V16/V53) |
| M1-V02 | Modèle Donor/Partner | **Tranché** : `Donor` = bailleur financier, `Partner` = mise en œuvre/institutionnel/autre |
| M1-V03 | Mapping permissions/rôles exact M1 | **Appliqué** : V17 + V53 (start/return/reject) |
| M1-V04 | Règles de clôture BF-M1-10 | **Arbitré** : statut engagé, non déjà clôturé, note de clôture |
| M1-V05 | Contenu `summary` tant que M3 absent | **Arbitré** : compteurs structure + compléments M1 |
| M1-V06 | Modèle historique/version projet | **Tranché** : table `project_history` + audit |
| M1-V07 | Contrat `POST /activities` et rattachement sous-composante | **Tranché** : racine `/activities` avec `projectId`/`subcomponentId` |
| M1-V08 | RG-31 partage bailleur/partenaire | **Hors M1** (partages projet A1.2 en lecture seule) |

## 10. Definition of Done (lot)

- Code compilé, tests pertinents verts.
- Aucun endpoint sans OpenAPI (N-09).
- Audit des actions sensibles.
- Contrôles droits + périmètre.
- SUIVI_AVANCEMENT.md mis à jour dans le même commit.

## 11. Finalisation M1 (2026-12-05)

| Élément | Contenu |
|---|---|
| Migration | `V53__finalize_m1_projects_donors_partners.sql` (additive) |
| Projet | `general_objective`, `beneficiaries_target`, `created_by`, `started_at`, filtres zone, fiche modifiable seulement en `EN_PREPARATION`, soumission renforcée |
| Workflow | `/start` (`APPROUVE`→`EN_COURS`), `/return` et `/reject` (`SOUMIS`→`EN_PREPARATION`, motifs obligatoires, actions/historique distincts) |
| Bailleurs | `DonorService` + `/api/v1/donors` (CRUD, unicité, archivage/restauration, blocage si projets ouverts, scoping organisation) |
| Partenaires | `PartnerService` + `/api/v1/partners` (types, unicité, pagination, archivage, scoping), liens projet conservés |
| Zones | Multi-niveaux, chaîne d'ancêtres contrôlée, déduplication, niveau le plus profond exposé, filtres région/département/commune/village |
| Affectations | Contrôle d'appartenance de l'utilisateur à l'organisation du projet, zone limitée au projet |
| Tests | `DonorIntegrationTest` (3), `PartnerIntegrationTest` (7), `ProjectIntegrationTest` (13), `ProjectStructureIntegrationTest` (5) ; suite complète **315 tests verts** |
