<!-- ADR M8 beneficiaires menages interventions. -->
# ADR-0022 — Modèle M8 bénéficiaires, ménages et interventions

## Statut
Accepté (2026-12-04), finalisé (2026-12-06) — M8-V01..V06 implémentés et testés ; migrations additives V62/V63.

## Contexte
Catalogue §9 définit individus/ménages, doublons, interventions, qualification direct/indirect, comptage unique et contraintes de sensibilité des données nominatives. Le socle M8 (V30/V31) livrait les tables et permissions minimales ; la finalisation devait couvrir le cycle de vie complet, la fusion non destructive, l’historique, les comptages uniques fiables et la confidentialité.

## Décisions
- **M8-V01 — minimisation et confidentialité** : champs nominatifs limités au nécessaire ; lecture nominative sous `beneficiary:read_nominative` / `household:read_nominative` ; vulnérabilité sous `beneficiary:read_sensitive` ; masquage backend systématique (`***`, champs sensibles null) dans les listes, recherches, détails et exports ; consultations sensibles auditées.
- **M8-V02 — individus et ménages séparés** : UUID opaques, chef de ménage relié à un individu, membres historisés (`started_at`, `ended_at`, `active`), scission et transfert avec lignage (`household_lineage`).
- **M8-V03 — direct/indirect** : qualification portée par l’inscription projet et par l’intervention ; l’intervention fait foi pour le comptage, l’inscription pour le périmètre projet.
- **M8-V04 — doublons et fusion** : score heuristique explicable (nom normalisé, date de naissance/âge, sexe, téléphone, pièce, village), cas persistés au-delà du seuil, signalement manuel possible, décision humaine auditée. La fusion est non destructive : source `MERGED` + `merged_into_id`, références actives réaffectées ou marquées `MERGED`, historique conservé.
- **M8-V05 — interventions et comptage** : workflow `DRAFT -> SUBMITTED -> VALIDATED` avec `REJECTED` (retour correction) et transitions explicites ; preuves UUID souples M10 ; comptage unique par `DISTINCT` sur l’union inscriptions actives + interventions validées, jamais une somme.
- **M8-V06 — périmètre et permissions** : contrôle systématique du périmètre projet/organisation (`ScopeGuard`, `projectRestriction`) ; permissions complémentaires et mappings opérationnels en V63 ; ADMIN exclu de tous les droits M8.

## Implémentation
- **V62** (additive, V30/V31 inchangées) : statuts et versions des individus/ménages/inscriptions/interventions, âge de repli, vulnérabilité encadrée, chef de ménage, zone et responsable d’intervention, horodatages de workflow, motifs et survivants de doublons, table `beneficiary_history`, index et triggers append-only.
- **V63** : 12 permissions complémentaires (`history:read`, `status:update`, `read_sensitive`, `export`, `merge`, `beneficiary_project:*`, `intervention:submit/reject`, etc.), mappings DIR/COORD/CP/SE/SUP/AGENT, garde-fou ADMIN, index RBAC.
- **API** : cycle de vie complet des individus, ménages, membres, inscriptions, interventions, doublons/fusion, recherche, chronologies, statistiques uniques et exports CSV.
- **Tests** : `BeneficiaryIntegrationTest` couvre cycle complet et comptage, doublons/fusion non destructive, signalement/fusion directe, workflow, permissions/périmètre/masquage, exports masqués et scission/transfert de ménage.

## Conséquences
- Statistiques de bénéficiaires uniques cohérentes malgré les interventions et inscriptions multiples.
- Aucune donnée historique ne disparaît lors d’une fusion ; les décisions restent traçables.
- Les données nominatives ne sont jamais exposées par défaut, y compris aux profils de direction et à ADMIN.
- Le matching reste heuristique et explicable ; le ML/biométrie et le chiffrement applicatif restent hors périmètre.
- Les preuves documentaires restent des UUID souples jusqu’à l’intégration M10 complète.
