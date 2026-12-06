<!-- Recette et inventaire M8 Beneficiaires, menages et interventions. -->
# Recette M8 — Bénéficiaires, ménages et interventions

## Références
- Catalogue API §9 p.29-31
- Branche : `main`
- Cadrage : `docs/cadrage/M8_BENEFICIAIRES_MENAGES_INTERVENTIONS_CADRAGE.md`
- ADR : `docs/adr/ADR-0022-modele-m8-beneficiaires-menages-interventions.md`
- Migrations : V30/V31 (socle) + V62/V63 (finalisation additive)

## Vérification
- `.\mvnw.cmd -B -DskipTests compile` : BUILD SUCCESS
- `.\mvnw.cmd -B -Dtest=BeneficiaryIntegrationTest test` : **7/7 PASS** (Docker/Testcontainers)
- `.\mvnw.cmd -B verify` : **BUILD SUCCESS, 354 tests**, 0 échec, 0 erreur (2026-12-06)
- Flyway : **V63** appliquée, 63 migrations ; triggers `beneficiary_history` vérifiés.
- OpenAPI régénéré depuis `/v3/api-docs` : **329 paths, 484 schémas**.

## Couverture fonctionnelle
- Individus : identifiant interne opaque, nom, date de naissance ou âge, sexe optionnel, contact et pièce optionnels, village, vulnérabilité encadrée, statut, historique et chronologie.
- Ménages : code, localisation, chef relié à un individu, notes, statut, membres actifs, relations encadrées, taille, historique et lignage.
- Inscriptions projet : bénéficiaire multi-projets, projet, zone, catégorie, type (`INDIVIDUAL/HOUSEHOLD_HEAD/HOUSEHOLD_MEMBER/OTHER`), direct/indirect, statut, dates d’inscription/sortie.
- Interventions : type, projet, activité, bénéficiaire ou ménage, date, zone, quantité/unité, justificatifs UUID, responsable, statut et workflow.
- Doublons : détection heuristique explicable, candidats triés par score, persistance des cas, signalement manuel, comparaison, résolution `KEEP_SEPARATE`/`MERGE`, fusion non destructive et historique des décisions.
- Comptages : directs, indirects, individuels, ménages, membres, total et uniques, avec règles documentées et sans double comptage entre interventions, activités ou projets.
- Confidentialité : permissions lecture/modification, accès nominatif dédié, masquage des champs sensibles, audit des consultations sensibles, exports sécurisés et restrictions interprojets/interorganisations.
- Recherche, chronologies individu/ménage/intervention, exports CSV UTF-8 (BOM, `;`) plafonnés à 5 000 lignes et audités.

## Endpoints couverts
- Individus : GET/POST `/beneficiaries`, GET/PATCH `/beneficiaries/{id}`, PATCH `/beneficiaries/{id}/status`, GET `/beneficiaries/search`, GET `/beneficiaries/{id}/history|timeline`, GET `/beneficiaries/statistics/unique`, GET `/beneficiaries/export`.
- Inscriptions : GET/POST `/beneficiaries/{id}/projects`, PATCH/DELETE `/beneficiaries/{id}/projects/{enrollmentId}`.
- Doublons/fusion : POST `/beneficiaries/duplicate-check` (alias `/beneficiaries/duplicates/check`), POST `/beneficiaries/duplicates/signal`, GET `/beneficiaries/duplicates`, GET `/beneficiaries/duplicates/{caseId}`, POST `/beneficiaries/duplicates/{caseId}/resolve`, POST `/beneficiaries/{id}/merge`.
- Ménages : GET/POST `/households`, GET/PATCH `/households/{id}`, PATCH `/households/{id}/status`, GET/POST `/households/{id}/members`, DELETE `/households/{id}/members/{memberId}`, GET `/households/{id}/history|timeline|lineage`, POST `/households/{id}/split`, POST `/households/{id}/transfer-member`, GET `/households/export`.
- Interventions : GET/POST `/interventions`, GET/PATCH `/interventions/{id}`, POST `/interventions/{id}/submit|validate|reject`, GET `/interventions/{id}/history`.

## Scénarios testés (`BeneficiaryIntegrationTest`, 7/7)
1. Cycle complet individu → ménage → membre → inscriptions → interventions validées : historique, chronologie, comptage unique (2 individus, 1 direct, 1 indirect, 1 ménage, 1 membre), clôture d’inscription et de membre.
2. Détection de doublon, cas `OPEN`, résolution `MERGE` : source conservée en `MERGED` avec `mergedIntoId`, inscriptions source marquées `MERGED`, historique `MERGED`, source exclue du comptage unique.
3. Signalement manuel entre deux individus, consultation du cas, fusion directe auditée et refus d’une seconde fusion de la source.
4. Workflow intervention : validation directe refusée, `submit` → `validate`, modification d’une intervention validée refusée, rejet sans motif refusé, rejet motivé, correction puis resoumission, historique.
5. RBAC/périmètre/confidentialité : 403 sans permission, 404 inter-organisation, masquage `***`/null sans `read_nominative`/`read_sensitive`, accès complet avec droits.
6. Exports CSV : contenu complet avec droits, masquage sans droits nominatifs, export ménages protégé.
7. Scission de ménage avec lignage `SPLIT`, refus de transfert incohérent, membres déplacés conservés.

## Permissions M8
- V31 : `beneficiary:read`, `read_nominative`, `create`, `update`, `duplicate_check`, `duplicate_resolve`, `stats_unique`, `household:read`, `read_nominative`, `create`, `update`, `member_manage`, `intervention:read`, `create`, `update`, `validate`.
- V63 : `beneficiary:history:read`, `status:update`, `read_sensitive`, `export`, `merge`, `household:history:read`, `status:update`, `export`, `beneficiary_project:read`, `beneficiary_project:update`, `intervention:submit`, `intervention:reject`.
- Mappings opérationnels : DIR, COORD, CP, SE, SUP, AGENT. Aucun droit M8 pour ADMIN (garde-fou V63).

## Arbitrages appliqués
- M8-V01 : masquage backend par défaut, permissions nominative/sensible, audit des consultations sensibles.
- M8-V02 : individus/ménages séparés, membres historisés, scission/transfert avec lignage.
- M8-V03 : direct/indirect sur inscription projet et intervention.
- M8-V04 : score heuristique, cas persistés, décision humaine auditée, fusion non destructive.
- M8-V05 : workflow intervention `DRAFT -> SUBMITTED -> VALIDATED` (+ `REJECTED`), preuves UUID souples, comptage DISTINCT.
- M8-V06 : périmètre projet/organisation, restrictions interprojets, ADMIN technique exclu.

## Règles de comptage
1. `DISTINCT` sur l’union des inscriptions actives et des interventions validées ; aucune somme d’interventions, d’activités ou de projets.
2. Direct prioritaire : un individu direct et indirect n’est compté qu’une fois en direct.
3. Membres actifs d’un ménage avec intervention validée comptés indirects puis dédupliqués.
4. Interventions `DRAFT`, `SUBMITTED` et `REJECTED` exclues.
5. Bénéficiaires `MERGED` exclus ; références actives réaffectées au survivant, historique conservé.

## Résidus assumés
- Matching probabiliste/ML et biométrie hors scope ; score heuristique explicable uniquement.
- Chiffrement applicatif champ à champ non implémenté (à cadrer sécurité/RGPD).
- Preuves documentaires en UUID souples, sans validation dure contre M10.
- Notifications de workflow et exports PDF/XLSX M8 hors périmètre backend.
