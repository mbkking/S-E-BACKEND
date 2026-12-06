<!-- Document de cadrage M8 Beneficiaires, menages et interventions. -->
# Cadrage M8 — Bénéficiaires, ménages et interventions

## Métadonnées
- Module : M8 — Bénéficiaires, ménages et interventions
- Source : Catalogue API §9 p.29-31
- Branche : `main`
- Statut : **finalisé (V30/V31 + V62/V63, 2026-12-06)**
- Date : 2026-12-06

## Périmètre Catalogue (§9)
Gestion des ménages et individus, membres, qualification direct/indirect, rapprochements de doublons, interventions successives et comptages uniques.

## Règles métier / validations (SOURCE)
- Individu et ménage sont deux unités distinctes, chacun avec identifiant interne opaque unique.
- Direct/indirect est qualifié au niveau projet ou intervention, pas uniquement au niveau du dossier personne.
- Alerte de doublon présente des candidats ; aucune fusion automatique sur la seule similarité du nom.
- Décision humaine de rapprochement/fusion contrôlée et auditée ; conserver les identifiants et historiques de référence.
- Plusieurs interventions pour le même bénéficiaire ne comptent qu’une seule fois dans les bénéficiaires uniques.
- Minimiser les données personnelles, limiter l’accès nominatif et tracer les consultations sensibles.

## Endpoints Catalogue
| Méthode | Endpoint | Fonction | Droits indicatifs |
|---|---|---|---|
| GET | `/beneficiaries` | q, projectId, type, status, zoneId, page, size | AGENT/SUP/SE selon périmètre |
| GET | `/beneficiaries/search` | recherche nominative ou masquée | Périmètre + droit nominatif |
| GET | `/beneficiaries/statistics/unique` | comptage DISTINCT par filtres | SE/DIR agrégé |
| GET | `/beneficiaries/export` | export CSV masqué, plafonné et audité | Périmètre + `beneficiary:export` |
| POST | `/beneficiaries` | créer dossier individu | AGENT/SUP |
| GET | `/beneficiaries/{beneficiaryId}` | fiche bénéficiaire | Périmètre + droit nominatif |
| PATCH | `/beneficiaries/{id}` | modifier/correction | AGENT/SUP |
| PATCH | `/beneficiaries/{id}/status` | activer/inactiver un individu | SUP/SE |
| GET | `/beneficiaries/{id}/history` | historique append-only | Périmètre + droit historique |
| GET | `/beneficiaries/{id}/timeline` | chronologie agrégée (inscriptions, interventions, ménages, historique) | Périmètre + droit historique |
| GET | `/beneficiaries/{id}/projects` | inscriptions projet | Périmètre projet |
| POST | `/beneficiaries/{id}/projects` | inscrire projet + qualifier direct/indirect | AGENT/SUP |
| PATCH | `/beneficiaries/{id}/projects/{enrollmentId}` | corriger une inscription | AGENT/SUP |
| DELETE | `/beneficiaries/{id}/projects/{enrollmentId}` | clore une inscription (`EXITED`) | AGENT/SUP |
| POST | `/beneficiaries/{id}/merge` | fusion non destructive vers un survivant | SE/SUP |
| POST | `/beneficiaries/duplicate-check` | candidats similaires (alias `/beneficiaries/duplicates/check`) | AGENT/SUP/SE |
| POST | `/beneficiaries/duplicates/signal` | signalement manuel entre deux individus existants | AGENT/SUP/SE |
| GET | `/beneficiaries/duplicates` | rapprochements à examiner | SUP/SE |
| GET | `/beneficiaries/duplicates/{caseId}` | détail d’un cas | SUP/SE |
| POST | `/beneficiaries/duplicates/{caseId}/resolve` | `KEEP_SEPARATE` ou `MERGE` contrôlée | SE/superviseur habilité |
| POST | `/households` | créer ménage | AGENT/SUP |
| GET | `/households` | q, projectId, status, zoneId | AGENT/SUP/SE |
| GET | `/households/export` | export CSV masqué, plafonné et audité | Périmètre + `household:export` |
| GET | `/households/{householdId}` | fiche ménage | Périmètre + droit nominatif |
| PATCH | `/households/{id}` | modifier ménage | AGENT/SUP |
| PATCH | `/households/{id}/status` | activer/inactiver/dissoudre | SUP/SE |
| GET | `/households/{id}/members` | membres actifs | Périmètre ménage |
| POST | `/households/{id}/members` | rattacher individu/relation | AGENT/SUP |
| DELETE | `/households/{id}/members/{memberId}` | clore relation membre, historiser | SUP |
| GET | `/households/{id}/history` | historique ménage | Périmètre + droit historique |
| GET | `/households/{id}/timeline` | chronologie du ménage | Périmètre + droit historique |
| POST | `/households/{id}/split` | scinder un ménage avec lignage | SUP |
| POST | `/households/{id}/transfer-member` | transférer un membre avec lignage | SUP |
| GET | `/households/{id}/lineage` | lignage des scissions/transferts | Périmètre ménage |
| POST | `/interventions` | enregistrer intervention (`DRAFT`) | AGENT |
| GET | `/interventions` | beneficiaryId, householdId, projectId, type, status, from, to | Périmètre projet |
| GET | `/interventions/{id}` | détail intervention/justificatifs | Périmètre projet |
| PATCH | `/interventions/{id}` | corriger `DRAFT`/`REJECTED` | Agent autorisé/SUP |
| POST | `/interventions/{id}/submit` | soumettre pour validation | AGENT/SUP |
| POST | `/interventions/{id}/validate` | valider une intervention soumise | SUP/SE |
| POST | `/interventions/{id}/reject` | rejeter avec motif, retour correction | SUP/SE |
| GET | `/interventions/{id}/history` | historique de l’intervention | Périmètre projet |

## Contrats JSON de référence (SOURCE)
- Contrôle doublon : `projectId`, `candidate{fullName,birthDate,ageYears,gender,phone,nationalIdRef,villageId,householdId}`.
- Signalement manuel : `beneficiaryId`, `candidateBeneficiaryId`, `note`.
- Fusion : `survivorId`, `reason`.
- Intervention : `projectId, beneficiaryId, householdId, type, directIndirect, occurredAt, quantity, unit, activityId, zoneId, responsibleUserId, evidenceDocumentIds[]`.

## Arbitrages appliqués (M8-V01..V06)
- **M8-V01 (données nominatives/RGPD minimal)** : champs nominaux strictement nécessaires ; accès nominatif restreint par `beneficiary:read_nominative`/`household:read_nominative` ; données de vulnérabilité conditionnées par `beneficiary:read_sensitive` ; consultations sensibles auditées (`BENEFICIARY_READ_NOMINATIVE`, `BENEFICIARY_READ_SENSITIVE`, `HOUSEHOLD_READ_NOMINATIVE`) ; masquage backend (`***`, champs null) hors droit, y compris listes, recherches, détails et exports.
- **M8-V02 (modèle identité)** : `beneficiaries` (individus) et `households` séparés, UUID opaques internes ; relation membre historisée (`household_members` avec `started_at`/`ended_at`/`active`) ; chef de ménage relié à un individu.
- **M8-V03 (direct/indirect)** : qualification portée par inscription projet `beneficiary_projects.direct_indirect` et par intervention `interventions.direct_indirect` ; l’intervention fait foi pour le comptage, l’inscription projet pour le périmètre projet.
- **M8-V04 (doublons/fusion)** : `duplicate-check` calcule un score heuristique (nom normalisé, date de naissance/âge, sexe, téléphone, pièce d’identité, village) ; cas persisté à partir de 40, candidat affiché à partir de 30 ; aucune fusion automatique. Cas `duplicate_cases` avec décision `KEEP_SEPARATE|MERGE`, survivant, source fusionnée, motifs et audit. La fusion est non destructive : source conservée en `MERGED`, `merged_into_id` renseigné, références actives réaffectées ou marquées `MERGED`, historique conservé.
- **M8-V05 (interventions/workflow)** : intervention `DRAFT -> SUBMITTED -> VALIDATED`, avec `REJECTED` (retour correction) ; transitions explicites `submit`/`validate`/`reject`, motif de rejet obligatoire ; preuves UUID souples M10. Comptage unique = `COUNT(DISTINCT ...)` sur l’union des inscriptions actives et interventions validées, jamais une somme d’interventions, d’activités ou de projets.
- **M8-V06 (périmètre/permissions)** : AGENT/SUP/SE/CP/COORD/DIR selon périmètre projet et droits nominatifs ; `ScopeGuard.projectRestriction` limite les lectures interprojets ; toutes écritures et consultations sensibles auditées ; `ADMIN` reste strictement technique et ne reçoit aucun droit M8.

## Statuts et historique
- Individu : `ACTIVE`, `INACTIVE`, `MERGED`.
- Ménage : `ACTIVE`, `INACTIVE`, `DISSOLVED`.
- Inscription projet : `ACTIVE`, `EXITED`, `MERGED`.
- Intervention : `DRAFT`, `SUBMITTED`, `VALIDATED`, `REJECTED`.
- Cas de doublon : `OPEN`, `RESOLVED`.
- `beneficiary_history` est append-only (`BENEFICIARY`, `HOUSEHOLD`, `BENEFICIARY_PROJECT`, `INTERVENTION`, `DUPLICATE_CASE`) avec triggers SQL interdisant `UPDATE`/`DELETE`.

## Règles de comptage documentées
1. Comptage par `DISTINCT` sur l’union des inscriptions actives et des interventions validées ; aucune somme d’interventions, d’activités ou de projets.
2. Un individu présent à la fois en direct et en indirect est compté une seule fois en direct.
3. Les membres actifs d’un ménage ayant une intervention validée sont comptés indirects, puis dédupliqués avec les individus déjà comptés.
4. Les interventions `DRAFT`, `SUBMITTED` et `REJECTED` sont exclues du comptage.
5. Les bénéficiaires fusionnés (`MERGED`) sont exclus ; leurs références actives sont réaffectées au survivant sans supprimer l’historique.

## Permissions M8 (V31 + V63)
- Individus : `beneficiary:read`, `read_nominative`, `read_sensitive`, `create`, `update`, `status:update`, `history:read`, `duplicate_check`, `duplicate_resolve`, `merge`, `stats_unique`, `export`.
- Ménages : `household:read`, `read_nominative`, `create`, `update`, `status:update`, `history:read`, `member_manage`, `export`.
- Inscriptions : `beneficiary_project:read`, `beneficiary_project:update`.
- Interventions : `intervention:read`, `create`, `update`, `submit`, `validate`, `reject`.
- Mappings : DIR (lecture agrégée/export), COORD (lecture nominative), CP (gestion terrain dans son périmètre), SE/SUP (workflow complet, fusion, données sensibles), AGENT (saisie périmètre). Aucun mapping ADMIN.

## Exports
- CSV UTF-8 avec BOM et séparateur `;`, plafonné à 5 000 lignes.
- Masquage selon les droits nominatif/sensible, audit de l’export, aucun accès inter-organisation.

## Hors scope MVP
- Matching probabiliste avancé/ML, déduplication externe biométrique.
- Chiffrement champ à champ applicatif (à cadrer sécurité si requis).
- Gestion documentaire M10 complète (preuves UUID souples).
- Fusion automatique sans décision humaine.
