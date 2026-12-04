<!-- ADR M7 évaluations et recommandations. -->
# ADR-0021 — Modèle M7 évaluations et recommandations

## Statut
Accepté (2026-12-04) — M7-V01..V05 validés, MVP implémenté/testé.

## Contexte
Catalogue §8 définit évaluations, critères OCDE-CAD, questions, méthodes, constats, preuves, recommandations et workflow de publication.

## Décisions proposées
- **M7-V01** : workflow évaluation `PLANNED/DRAFT/SUBMITTED/APPROVED/PUBLISHED`.
- **M7-V02** : preuves comme références UUID souples, sans dépendance M10.
- **M7-V03** : workflow recommandation `OPEN/IN_PROGRESS/IMPLEMENTED/VERIFIED/CANCELLED`.
- **M7-V04** : export MVP JSON/CSV/stub explicite ; PDF/Word différé.
- **M7-V05** : critères OCDE-CAD en liste contrôlée.

## Conséquences
- Permet un M7 MVP livrable sans M10 ni moteur documentaire.
- Nécessite extension ultérieure pour rapports Word/PDF riches et gestion documentaire M10.
