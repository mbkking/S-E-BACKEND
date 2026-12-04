<!-- Document de cadrage M8 Beneficiaires, menages et interventions. -->
# Cadrage M8 — Bénéficiaires, ménages et interventions

## Métadonnées
- Module : M8 — Bénéficiaires, ménages et interventions
- Source : Catalogue API §9 p.29-31
- Branche : `m8-beneficiaires-menages-interventions`
- Statut : E0 cadrage (arbitrages à valider)
- Date : 2026-12-04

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
| GET | `/beneficiaries` | q, projectId, type, zoneId, page, size | AGENT/SUP/SE selon périmètre |
| POST | `/beneficiaries` | créer dossier individu | AGENT/SUP |
| GET | `/beneficiaries/{beneficiaryId}` | fiche bénéficiaire | Périmètre + droit nominatif |
| PATCH | `/beneficiaries/{id}` | modifier/correction | AGENT/SUP |
| POST | `/beneficiaries/duplicate-check` | candidats similaires | AGENT/SUP/SE |
| GET | `/beneficiaries/{id}/history` | interventions/changements autorisés | Périmètre + droit nominatif |
| POST | `/households` | créer ménage | AGENT/SUP |
| GET | `/households` | q, projectId, zoneId | AGENT/SUP/SE |
| GET | `/households/{householdId}` | fiche ménage | Périmètre + droit nominatif |
| PATCH | `/households/{id}` | modifier ménage | AGENT/SUP |
| POST | `/households/{id}/members` | rattacher individu/relation | AGENT/SUP |
| DELETE | `/households/{id}/members/{memberId}` | clore relation membre, historiser | SUP |
| POST | `/beneficiaries/{id}/projects` | inscrire projet + qualifier direct/indirect | AGENT/SUP |
| POST | `/interventions` | enregistrer intervention | AGENT |
| GET | `/interventions` | beneficiaryId, householdId, projectId, type, from, to | Périmètre projet |
| GET | `/interventions/{id}` | détail intervention/justificatifs | Périmètre projet |
| PATCH | `/interventions/{id}` | corriger selon statut/version | Agent autorisé/SUP |
| POST | `/interventions/{id}/validate` | valider intervention si workflow activé | SUP/SE |
| GET | `/beneficiaries/statistics/unique` | comptage DISTINCT par filtres | SE/DIR agrégé |
| GET | `/beneficiaries/duplicates` | rapprochements à examiner | SUP/SE |
| POST | `/beneficiaries/duplicates/{caseId}/resolve` | KEEP_SEPARATE ou MERGE contrôlée | SE/superviseur habilité |
| GET | `/households/{id}/history` | historique ménage | Périmètre + droit nominatif |

## Contrats JSON de référence (SOURCE)
- Contrôle doublon : `projectId`, `candidate{fullName,birthDate,householdId,villageId}`.
- Intervention : `projectId, beneficiaryId, householdId, type, directIndirect, occurredAt, quantity, unit, activityId, evidenceDocumentIds[]`.

## Arbitrages proposés (à valider avant M8-E1)
- **M8-V01 (données nominatives/RGPD minimal)** : MVP stocke champs nominaux strictement nécessaires (nom, date naissance optionnelle, sexe optionnel, contact optionnel) ; accès nominatif restreint par permission dédiée `beneficiary:read_nominative`/`household:read_nominative` ; consultations sensibles auditées. Masquage/agrégation par défaut hors droit nominatif.
- **M8-V02 (modèle identité)** : `beneficiaries` (individus) et `households` séparés, UUID opaques internes ; relation membre historisée (`household_members` avec start/end/status).
- **M8-V03 (direct/indirect)** : qualification portée par inscription projet `beneficiary_projects.direct_indirect` et/ou intervention `interventions.direct_indirect` ; l’intervention fait foi pour le comptage par intervention, l’inscription projet pour le périmètre projet.
- **M8-V04 (doublons/fusion)** : `duplicate-check` crée/retourne candidats avec score heuristique simple (nom normalisé + date naissance/village) ; aucune fusion auto. Cas `duplicate_cases` avec décision `KEEP_SEPARATE|MERGE`, audit obligatoire, conservation identifiants source/cible.
- **M8-V05 (interventions/workflow)** : intervention `DRAFT|SUBMITTED|VALIDATED|REJECTED` MVP (workflow activable simple) ; `evidenceDocumentIds` UUID souples (M10). Comptage unique = `COUNT(DISTINCT beneficiary_id)` selon filtres.
- **M8-V06 (périmètre/permissions)** : AGENT/SUP/SE selon périmètre projet et droits nominatifs ; SE/DIR agrégé pour statistiques uniques. Toutes écritures auditées.

## Hors scope MVP
- Matching probabiliste avancé/ML, déduplication externe biométrique.
- Chiffrement champ à champ applicatif (à cadrer sécurité si requis).
- Gestion documentaire M10 complète (preuves UUID souples).
