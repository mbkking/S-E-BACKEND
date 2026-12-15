# Note d'intégration : branche `binov/retours-integration`

**À l'attention du développeur backend.** Rédigée le 14/12/2026.

Cette branche réunit les corrections et les fonctionnalités nées de la **recette complète** du
projet de démonstration PRO-AGRI. Ce projet a été mené de bout en bout : montage, suivi-évaluation,
finances, rapports, évaluation, clôture. Le front correspondant est poussé sur
`S-E-FRONT`, branche `feat/modules-m04-m10`.

- Base de la branche : `7603ae8`.
- 36 commits, 128 fichiers, 17 migrations (V76 à V92).

---

## 1. ⚠️ À lire avant tout : la branche ne se fusionne pas telle quelle

`main` a avancé depuis la base, avec 17 commits (lots 5 à 9, saasbinov). Deux conséquences.

### a) Numéros de migration en collision
`main` et cette branche utilisent **les mêmes numéros V76 à V90** pour des migrations différentes.
Flyway refusera de démarrer, ou appliquera une migration à la place d'une autre.

| Version | sur `main` | sur cette branche |
|---|---|---|
| V76 | roles_per_organization | collection_read_and_import_permissions |
| V77 | logframe_causal_links | risk_coordination_permissions |
| V78 | project_incidents | create_collection_connectors |
| V79 | project_incidents_enrichment | m11_accounting_core |
| V80 | logframe_causal_link_type | m11_expense_chain |
| V81 | notifications_inbox | m11_finance_roles_documents |
| V82 | report_templates_and_sections | m11_accented_reference_labels |
| V83 | document_metadata_enrichment | m11_treasury |
| V84 | organization_invitations | m11_donor_agreements |
| V85 | documents_fulltext_search | m11_closing_assets |
| V86 | platform_admin_base | user_notifications |
| V87 | platform_clients_licenses | finance_document_access |
| V88 | platform_modules_entitlements | cp_beneficiary_counts |
| V89 | platform_invitations | indicator_data_source |
| V90 | platform_client_profile_fields | analysis_cross_reading |
| V91 | — | expense_short_circuit |
| V92 | — | donor_documents_and_fund_requests |

**Procédure recommandée :**
1. Créer une branche d'intégration depuis `main` à jour.
2. Fusionner `binov/retours-integration` dedans, ou la rebaser dessus.
3. **Renuméroter les 17 migrations de cette branche à la suite de `main`**, en **gardant leur ordre
   relatif** : V76 → V91, V77 → V92 … V92 → V107. Les migrations M11 dépendent les unes des autres
   (V79 → V80 → … → V85).
4. Relire chaque migration renumérotée **contre le schéma de `main`**, en particulier :
   - **notifications** : `main` a `V81__notifications_inbox` et cette branche
     `V86__user_notifications`. Ce sont probablement deux implémentations du même besoin. **Il faut
     en garder une** et adapter `f95d438` (notifications de workflow projets et dépenses) ;
   - **rôles par organisation** (`main` V76) : les migrations de droits de cette branche (V76, V77,
     V81, V87, V88) insèrent des permissions et des liaisons rôle → permission. Vérifier qu'elles
     ciblent bien le nouveau modèle des rôles ;
   - **budget** : `main` a ajouté « budget overview endpoint (lot 5) ». Cette branche a `9151bf7`
     (budget réel et lecture croisée) et la synthèse d'exécution. Vérifier qu'il n'y a pas de
     doublon fonctionnel.
5. Les environnements qui ont **déjà** appliqué les migrations de cette branche (la base locale de
   recette) devront être recréés, ou réparés avec `flyway repair` après la renumérotation.

### b) Fichiers modifiés des deux côtés (conflits à résoudre à la main)
- `collection/api/SubmissionController.java`
- `collection/application/SubmissionService.java`
- `document/api/DocumentController.java`
- `document/application/DocumentService.java`
- `logframe/application/LogframeService.java`
- `transversal/api/dto/ReportJobView.java`
- `transversal/application/TransversalService.java`
- `src/test/.../SeBackendApplicationTests.java`
- `src/test/.../persistence/FlywayMigrationIntegrationTest.java` : à mettre à jour avec la nouvelle
  liste de migrations.

---

## 2. Contenu de la branche, par domaine

### 2.1 Corrections de recette (11/12, B31 à B54)
Les numéros B renvoient à la fiche des retours BINOV.

| Commit | Objet |
|---|---|
| `b4cecd1` | Indicateurs : rétablir les mesures qualitatives et les ratios (B53) |
| `75c4417` | Rapports : périmètre, données nominatives et circuit de revue (B46 à B49) |
| `9e7e120` | Contrôles : séparation des tâches et contrôle des preuves (B33, B34, B38, B40, B45) |
| `045a192` | Collecte et documents : périmètre, lecture et import (B36, B37, B41, B42, B44) |
| `830aa4e` | Exécution, risques, authentification : missions, historique des mitigations, MFA (B31, B32, B39, B50) |
| `4efa271` | Projet, tableau de bord, risques : structure déplaçable, budget par devise, droits (B35, B51, B52, B54) |
| `ac7b9d8` | Collecte : connecteurs KoboToolbox et ODK Central (B43, V78) |

### 2.2 Module finances et comptabilité (M11, V79 à V85, V87, V91, V92)
- **Lot 1, socle comptable** (`16eb0a0`, V79) : plan de comptes, journaux, écritures.
- **Lot 2, chaîne de la dépense** (`f1f4624`, V80).
- **Lots 3 à 5** (`e3df0cf`, V83 à V85) :
  - trésorerie : comptes, arrêtés de caisse, rapprochements ;
  - bailleurs : conventions et tranches ;
  - clôture et immobilisations.
- **Droits des métiers financiers** (`798ecfa`, V81, puis `15d512a`, V87) : COMPTA et FIN peuvent
  ouvrir et télécharger les pièces.
- **Circuit court de la dépense** (`e961847`, V91). Voir `ExpenseRules`.
  - Trois types : `PURCHASE_ORDER`, `PETTY`, `ADVANCE`.
  - Bon de commande et petite dépense : demande → approbation → paiement.
  - Avance : demande → approbation → décaissement → justification → contrôle des pièces.
  - **R1** : rien n'est payé sans approbation.
  - **R2** : le directeur n'approuve que les demandes faites par un coordinateur.
  - **R3** : trois personnes distinctes.
  - Contrôles à la soumission :
    - bon de commande : un devis et un fournisseur ;
    - petite dépense : plafond (`petty_expense_ceiling`, 100 000 par défaut) et alerte de
      fractionnement sur 7 jours ;
    - avance : une seule avance non soldée par demandeur ;
    - refus si la ligne budgétaire est déjà dépassée.
- Commits associés :
  - `9dc27b5` : plus de nombre de devis exigé au contrôle financier ;
  - `07b7ede` : compte de charge exigé sur chaque pièce d'avance ;
  - `4c2a13c` : une demande se rattache à une activité du projet ;
  - `aeb5af3` : noms des acteurs dans la réponse ;
  - `5da36e0` : plafond de la petite dépense inférieur au seuil des devis.
- **Pièces de la convention et demande de tranche** (`3b3e4ed`, V92) :
  - `fin_donor_agreements.document_ids` (JSON texte) ;
  - sur `fin_donor_tranches` : `request_status` (PREPARED, SENT), `request_from`, `request_to`,
    `request_note`, `request_document_ids`, `requested_at/by`, `sent_at/by`.
  - Routes :
    - `PUT /api/v1/donor-agreements/{id}/documents` : pièces de la convention ;
    - `POST …/tranches/{t}/request` (`budget:revise`) : le financier prépare la demande. Refusée
      si une tranche précédente n'est pas reçue ou si la demande est déjà envoyée ;
    - `POST …/tranches/{t}/send` (`donor_report:read`) : envoi. **L'expéditeur doit être
      différent de celui qui a préparé**, sinon `ACCESS_DENIED` ;
    - `GET …/tranches/{t}/dossier` : dossier constitué automatiquement (dépenses justifiées de la
      période, activités réalisées, pièces).
- **Conventions plafonnées au budget du projet** (`79e4fbd`) :
  - la somme des conventions d'un projet, dans une même devise, doit rester inférieure ou égale à
    `projects.budget_amount`. Sinon le message est « augmentez d'abord le budget du projet » ;
  - `GET /api/v1/projects/{id}/donor-agreements/defaults` : valeurs proposées pour une nouvelle
    convention (budget, déjà conventionné, reste, dates du projet, bailleur, référence et règles
    de la convention précédente).

### 2.3 Tableaux de bord et analyse
- `245a542` : nombre de mesures validées par indicateur.
- `9151bf7` (V90) : budget réel et lecture croisée budget / réalisation.
- **Synthèse d'exécution** (`01db34d`, nouveau paquet `dashboard/synthesis`) :
  - `GET /api/v1/projects/{id}/synthesis` (`dashboard:project:read` ou `project:read`, avec contrôle
    du périmètre par `ScopeGuard`) ;
  - renvoie : budget, dépensé, reçu, taux financier, taux physique, et un arbre AXIS → COMPONENT →
    SUBCOMPONENT → activités, plus la série cumulée dépensé / reçu ;
  - **dépensé** = paiements des dépenses rattachées à l'activité (statuts PAID, CLOSED, SETTLED,
    DISBURSED, JUSTIFIED) ;
  - **physique** = avancement validé rapporté à la quantité prévue, **pondéré par le budget** aux
    niveaux supérieurs. Une activité est achevée si son statut est `ACHEVEE`.
  - Lecture seule, aucune migration.

### 2.4 Indicateurs
- `08cf4eb` (V89) : calcul automatique depuis le registre des bénéficiaires ou depuis
  l'avancement. Un indicateur calculé refuse la saisie manuelle (409).
- **`4e24b41` : cible de référence déterministe.**
  - Dans `IndicatorService.findTarget`, quand aucune période n'est demandée, on prenait la cible
    qui finit le plus tard. Avec des cibles **annuelles** (`period_type = 'ANNUAL'`), celle de la
    dernière année finit le même jour que la cible du projet : le choix dépendait de l'ordre de
    lecture.
  - Désormais, à date de fin égale, **la période la plus large l'emporte** (la cible du projet).
  - Vérifié : avec 3 cibles annuelles ajoutées temporairement, la performance de l'indicateur garde
    bien la cible du projet (500, atteinte 100 %).
  - Le front s'en sert pour le plan des cibles annuelles, via les routes existantes
    `POST /indicators/{id}/targets`. Il crée aussi la cible finale (`period_type = 'PROJECT'`) dès
    la création de l'indicateur.

### 2.5 Divers
- `5077ae4` : dates contrôlées contre la période du projet.
- `e2de4b5` (V88) : le CP voit le comptage des bénéficiaires de son projet.
- `13806ad` : rôle affiché dans l'équipe, affectation datée.
- `23af522` : message clair sur la saisie de vulnérabilité refusée.
- `77b565a` : trace d'audit des partenaires en JSON valide.
- `a570397` (V82) : libellés financiers en français accentué.
- `f95d438` (V86) : notifications de workflow. **Voir la collision avec `main` V81 (point 1a).**

---

## 3. Bugs connus

1. **Corrigé : enregistrer une mesure d'indicateur renvoyait 500 alors qu'elle était bien
   enregistrée** (`POST /indicators/{id}/realisations`). Cause : `IndicatorService.createRealisation`
   n'avait pas `@Transactional`. La mesure et l'historique étaient donc validés tout de suite, puis
   `AuditService.record` (`Propagation.MANDATORY`) levait `IllegalTransactionStateException`.
   Correction : `@Transactional` sur la méthode, qui devient atomique. Même défaut corrigé sur
   `DonorAgreementService.create` (création d'une convention bailleur). Vérifié : 201 et ligne
   d'audit écrite. **À vérifier aussi sur main** : toute méthode publique qui appelle
   `auditService.record` sans transaction ouverte a le même problème.
2. La route `DELETE /projects/{id}` n'accepte qu'un projet en préparation jamais soumis. C'est
   voulu. Un projet de test clôturé (« faim », PROJE-MBK) a été **supprimé logiquement en SQL**
   (`deleted_at`) dans la base locale uniquement. Une fonction « Archiver un projet clôturé »
   serait utile.

---

## 4. Ce qui n'est PAS dans les migrations (base locale de recette uniquement)

À ne pas chercher dans le code, et à ne pas reproduire en production :
- mots de passe des comptes de test remis à une valeur simple (hash argon2 recalculé en SQL) ;
- rôle **DEMO** avec toutes les permissions, et compte `demo@binov.local`, créés en SQL pour les
  présentations. La séparation des tâches reste active pour ce compte ;
- 4 projets de démonstration (PRJ-EAU-POT, PRJ-NUT-ENF, PRJ-EDU-FIL, PRJ-RES-CLI) **copiés en SQL**
  depuis PRO-AGRI. Leurs paiements partagent les écritures de journal de PRO-AGRI : ils sont faits
  pour la vue portefeuille, **pas pour une recette comptable** ;
- 498 bénéficiaires et interventions de test, lignes budgétaires B6 à B9 de PRO-AGRI.

---

## 5. Vérifications conseillées après intégration

1. `./mvnw verify`, y compris `FlywayMigrationIntegrationTest` mis à jour, sur une base **vide**.
2. Les tests de règles de dépense (`ExpenseRules`) : 3 personnes distinctes, R2, plafond de la
   petite dépense, avance non soldée.
3. Le parcours bailleur :
   - créer une convention au-delà du budget → refusée ;
   - préparer la demande de tranche 2 avant d'avoir reçu la tranche 1 → refusée ;
   - envoyer la demande avec le compte qui l'a préparée → 403.
4. `GET /projects/{id}/synthesis` sur un projet avec et sans axes, et avec une activité sans
   sous-composante (elle doit apparaître parmi les activités orphelines).
5. Un indicateur avec une cible PROJECT et des cibles ANNUAL : `GET /indicators/{id}/performance`
   doit renvoyer la cible PROJECT.
