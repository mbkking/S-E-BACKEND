<!-- Document ADR-0015-alignement-modele-projet-m1.md : decision d'alignement du modele projet V3 avec M1. -->
# ADR-0015 — Alignement modèle projet V3 avec M1

**Statut :** Accepté (validé par utilisateur le 2026-12-02)  
**Date :** 2026-12-02  
**Sources :** Catalogue API §2 p.8-11/p.38, CDC BF-M1, RG-01..05 ; Module 0 V3 `projects` ; SUIVI M1-V01.

## Contexte

Module 0 a créé la table `projects` (V3) comme ancre de périmètre : `id, organization_id, code, name, active, version`.  
M1 introduit un projet métier riche (bailleur, budget, dates, statut workflow, objectifs, zones, équipe, composantes, historique/versioning).

Il faut éviter de casser les FK existantes (`user_role_assignments.project_id`) et les contrôles de périmètre.

## Décision proposée

**Option A (recommandée)** : étendre la table `projects` existante par migrations additives M1.
- Conserver `id`, `organization_id`, `code`, `name`, `active`, `version`.
- Ajouter colonnes métier M1 (description, donor_id, budget, currency, dates, status, manager_id, timestamps workflow, etc.).
- Créer tables satellites M1 (`project_zones`, `project_objectives`, `project_components`, etc.) avec FK vers `projects.id`.
- Migrer/renommer la sémantique `ProjectRef` vers `Project` progressivement sans rupture des repositories Module 0.

## Conséquences

- Préserve les FK/périmètres Module 0.
- Nécessite migrations prudentes (colonnes nullables puis contraintes) et mise à jour des entités/repositories.
- Les services Module 0 qui lisent `ProjectRef` devront être adaptés.

## Alternatives

- **Option B** : nouvelle table `m1_projects` + synchro — doublon, risque d'incohérence.
- **Option C** : renommer/remplacer V3 — rupture migrations/historique, interdit.

## Validation

Option A confirmée par l'utilisateur le 2026-12-02. Extension additive appliquée en V15.
