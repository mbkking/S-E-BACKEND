<!-- ADR M7 évaluations et recommandations. -->
# ADR-0021 — Modèle M7 évaluations et recommandations

## Statut
Accepté (2026-12-04), révisé et finalisé le 2026-12-06 — M7-V01..V07 validés, implémentation V60/V61 testée.

## Contexte
Le Catalogue §8 définit les évaluations, critères OCDE-CAD, questions, méthodes, constats, preuves, recommandations et le workflow de validation/publication. Le MVP V28/V29 couvrait les tables et permissions initiales, sans suivi réel des recommandations, sans équipe d'évaluateurs, sans historique de workflow et sans exports PDF/Word.

## Décisions
- **M7-V01** : workflow évaluation `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED`, avec rejet motivé `SUBMITTED -> DRAFT`. Le plan n'est modifiable qu'en `PLANNED`/`DRAFT`.
- **M7-V02** : preuves comme références UUID souples (document M10) ou références externes, sans dépendance dure M10.
- **M7-V03** : workflow recommandation `OPEN -> IN_PROGRESS -> IMPLEMENTED -> VERIFIED -> CLOSED` (+ `CANCELLED`). `IMPLEMENTED` impose un avancement de 100 %. `CLOSED` exige une vérification préalable.
- **M7-V04** : exports réels JSON, CSV, PDF et DOCX. PDF généré sans nouvelle dépendance (PDF 1.4 minimal, Helvetica, pagination, Windows-1252) ; DOCX généré avec Apache POI (`poi-ooxml` 5.3.0) déjà présent.
- **M7-V05** : critères OCDE-CAD en liste contrôlée.
- **M7-V06** : équipe d'évaluation dans `evaluation_evaluators` (`LEAD/MEMBER/EXPERT/OBSERVER`) ; l'évaluateur principal de l'évaluation est synchronisé avec le rôle `LEAD`.
- **M7-V07** : traçabilité par `evaluation_history` (workflow), `recommendation_updates` (suivi) et `evaluation_report_versions` (instantané JSONB du rapport publié).

## Conséquences
- Le module couvre la planification, la réalisation, la validation, la publication et le suivi des recommandations jusqu'à leur clôture.
- Les migrations V60/V61 sont additives : V28/V29 restent intactes et les données existantes sont conservées.
- Les permissions M7 sont complétées et mappées aux profils opérationnels (`DIR/COORD/CP/SE/SUP`) ; ADMIN reste technique et n'obtient pas les nouvelles permissions métier.
- Les exports PDF/Word sont autonomes et ne dépendent ni d'un moteur documentaire externe ni de M10.
- Limites assumées : pas de signature électronique, pas de gabarits riches, preuves documentaires non validées contre M10.
