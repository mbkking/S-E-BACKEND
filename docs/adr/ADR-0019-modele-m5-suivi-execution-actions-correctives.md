<!-- Document ADR-0019-modele-m5-suivi-execution-actions-correctives.md : decisions de modele pour le module M5. -->
# ADR-0019 — Modèle M5 suivi d'exécution et actions correctives

**Statut :** Accepté (finalisation M5, 2026-12-06)  
**Date :** 2026-12-03  
**Sources :** Catalogue API §6 p.812-919 ; dépendances M1 `project_activities`, M3 indicateurs, M9 risques, M7 recommandations.

## Contexte

M5 ajoute le suivi d'avancement physique des activités, la détection des retards/écarts et les plans d'actions correctives. M1 expose déjà `project_activities` avec `quantity`, `unit`, `status` ; M3 fournit le taux d'atteinte des indicateurs ; M9 (risques) et M7 (recommandations) sont livrés. M10 (documents) est partiellement livré : les preuves restent des références souples JSONB.

## Décisions

1. **Statuts activité** : statuts Catalogue M5 (`PLANIFIEE, AFFECTEE, EN_COURS, EN_RETARD, ACHEVEE, ANNULEE`). Migration V24 additive, compatibilité `PLANNED` conservée. Une activité passe automatiquement `ACHEVEE` lorsque la quantité validée atteint la quantité planifiée ; elle est rouverte (`EN_COURS`) si une version corrective repasse sous 100 %.
2. **Progression activité** : table `activity_progress` avec quantité, unité, date, commentaire, preuves (JSONB UUIDs), workflow `DRAFT → SUBMITTED → VALIDATED/REJECTED`, version corrective (`corrective_of_progress_id`, `version_number`). La validation n'est possible que depuis `SUBMITTED` ; le rejet est motivé ; une correction d'un avancement validé crée une nouvelle version.
3. **Calcul taux exécution** : `quantité validée / quantité planifiée × 100` lorsque la quantité et l'unité sont comparables. Agrégation composante/projet par moyenne pondérée (`project_activities.weight`, défaut 1). Le taux d'exécution physique M5 reste strictement distinct du taux d'atteinte indicateur M3 (RG-21) : DTOs, endpoints et calculs séparés.
4. **Écarts et retards** : détection des activités en retard (date de fin prévue dépassée et statut non terminal), des écarts de réalisation (quantité validée < planifiée), des objectifs non atteints et des activités bloquées (indicateur `blocked`/`blocked_reason` ou retard non couvert par l'avancement). La variance expose causes et actions correctives liées.
5. **Actions correctives** : table `corrective_actions` + `corrective_action_updates` append-only. Statuts `OPEN → IN_PROGRESS → DONE`, plus `CANCELLED` (terminaux). Champs : description, cause, responsable, échéance, priorité, avancement 0-100, preuves, vérification (`verified_by/at`, `verification_comment`), clôture (`closed_by/at`, `close_comment`, `close_evidence`). La clôture et l'annulation passent par des endpoints dédiés ; la vérification est une transition séparée.
6. **Liens** : `activity_id` (FK dure M1), `project_id` (FK dure), `risk_id` (référence souple M9), `recommendation_id` (référence souple M7). Les contrôles vérifient l'appartenance au projet et l'organisation.
7. **Missions terrain** : `field_missions` enrichi (zone, responsable, équipe JSONB, programme, constats, preuves, dates réelles, validation). Workflow `PLANNED → IN_PROGRESS → DONE → VALIDATED`, plus `CANCELLED` ; validation réservée aux encadrants (`field_mission:validate`).
8. **Permissions** : `field_mission:read/create/update/validate` et `corrective_action:verify` (V57), jamais accordées à ADMIN (V52). Chaque transition est contrôlée par `@PreAuthorize`, `ScopeGuard` et historisée par audit.
9. **Migration** : finalisation M5 par **V57** strictement additive ; V24/V25 ne sont pas réécrites.

## Conséquences

- Migration prudente des statuts activité M1, sans casse destructive.
- Références M9/M7/M10 souples à re-lier lors de la généralisation documentaire.
- Le calcul d'avancement reste borné aux quantités comparables ; la pondération avancée par unité n'est pas implémentée (MVP).
