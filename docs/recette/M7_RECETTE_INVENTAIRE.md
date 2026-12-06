<!-- Recette et inventaire M7 Evaluations et recommandations. -->
# Recette M7 — Évaluations et recommandations

## Références
- Catalogue API §8 p.26-28
- Branche : `main`
- Cadrage : `docs/cadrage/M7_EVALUATIONS_RECOMMANDATIONS_CADRAGE.md`
- ADR : `docs/adr/ADR-0021-modele-m7-evaluations-recommandations.md`
- Migrations : V28/V29 (socle) + V60/V61 (finalisation additive)

## Vérification
- `.\mvnw.cmd -B -DskipTests compile` : BUILD SUCCESS
- `.\mvnw.cmd -B -Dtest=EvaluationIntegrationTest test` : **8/8 PASS** (Docker/Testcontainers)
- `.\mvnw.cmd -B verify` : **BUILD SUCCESS, 352 tests**, 0 échec, 0 erreur (2026-12-06)
- Flyway : **V61** appliquée, 61 migrations.
- OpenAPI régénéré depuis `/v3/api-docs` : **314 paths, 467 schémas**.

## Couverture fonctionnelle
- Création, type, projet, objectif, périmètre, méthodologie, période planifiée/réelle, statut, validation, publication.
- Équipe et évaluateurs (`LEAD/MEMBER/EXPERT/OBSERVER`), évaluateur principal synchronisé.
- Critères OCDE-CAD avec analyse, note, valeur 0-5, pondération, source de vérification et justification.
- Questions typées (`TEXT/YES_NO/SCALE/NUMBER/DATE/SELECT/MULTI_SELECT`), options, pondération, obligatoire, réponse et justification.
- Méthodes avec échantillonnage, description et source de vérification.
- Constats avec critère, description, analyse, source, importance et lien à une question ; preuves par document ou référence externe.
- Recommandations avec description, action proposée, priorité, responsable, échéance, statut, avancement, preuves, vérification et clôture ; lien au constat.
- Workflow d'évaluation `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED` avec rejet motivé.
- Workflow de recommandation `OPEN -> IN_PROGRESS -> IMPLEMENTED -> VERIFIED -> CLOSED` (+ `CANCELLED`).
- Historique d'évaluation, historique de recommandation et versions du rapport publié.
- Exports réels JSON, CSV, PDF et Word (DOCX).

## Endpoints couverts
- GET/POST `/evaluations`, GET/PATCH `/evaluations/{id}`
- POST `/evaluations/{id}/start|submit|reject|approve|publish`
- GET `/evaluations/{id}/history|report|report-versions`
- GET/POST `/evaluations/{id}/evaluators`, PATCH/DELETE `/evaluations/{id}/evaluators/{evaluatorId}`
- POST/GET `/evaluations/{id}/criteria`, PATCH `/evaluation-criteria/{id}`
- POST/GET `/evaluations/{id}/questions`, PATCH/DELETE `/evaluation-questions/{id}`, POST `/evaluation-questions/{id}/response`
- POST/GET `/evaluations/{id}/methods`, PATCH/DELETE `/evaluation-methods/{id}`
- POST/GET `/evaluations/{id}/findings`, PATCH/DELETE `/evaluation-findings/{id}`
- POST/GET `/findings/{id}/evidence`, DELETE `/evaluation-evidence/{id}`
- POST/GET `/evaluations/{id}/recommendations`
- GET `/recommendations`, GET `/recommendations/summary`
- GET/PATCH `/recommendations/{id}`, POST `/recommendations/{id}/assign|progress|implement|verify|close|cancel`
- GET `/recommendations/{id}/updates`
- GET `/evaluations/{id}/export?format=json|csv|pdf|docx`

## Scénarios testés (`EvaluationIntegrationTest`, 8/8)
1. Workflow complet, traçabilité, rapport, version publiée et exports JSON/CSV/PDF/Word réels.
2. Validations de soumission, rejet motivé, correction et resoumission ; blocage des modifications après approbation.
3. Affectation d'évaluateurs, promotion `LEAD`, démotion de l'ancien lead, retrait et synchronisation de l'évaluateur principal.
4. Suivi d'une recommandation du constat à la clôture : preuve, affectation, avancement, mise en œuvre, vérification, clôture, résumé et historique.
5. Transitions et validations strictes des recommandations (avancement 0-100, statuts, motifs, états terminaux).
6. Critères et questions : bornes de note/poids, options obligatoires, types `SCALE`, `MULTI_SELECT`, `DATE`.
7. RBAC et périmètre : 403 sans permission, SUP en lecture seule, 404 inter-organisation, liste vide hors périmètre.
8. Refus d'une recommandation liée à un constat d'une autre évaluation.

## Arbitrages appliqués
- M7-V01 : workflow évaluation `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED`.
- M7-V02 : preuves UUID souples (documentId) ou référence externe, sans FK M10.
- M7-V03 : recommandations `OPEN/IN_PROGRESS/IMPLEMENTED/VERIFIED/CLOSED/CANCELLED`.
- M7-V04 : exports réels JSON/CSV/PDF/DOCX (PDF sans dépendance externe ; Word via Apache POI).
- M7-V05 : critères OCDE-CAD contrôlés.
- M7-V06 : équipe d'évaluation et synchronisation du lead.
- M7-V07 : historique et versions de rapport persistés.

## Résidus assumés
- Gabarits PDF/Word avancés, signatures électroniques et moteur de scoring complexe hors scope.
- Lien preuve-document non validé contre M10 (UUID souple par conception).
- Pas de re-publication/versionnement au-delà de la première publication (workflow terminal).
- Notifications de workflow non émises (hors périmètre backend M7).
