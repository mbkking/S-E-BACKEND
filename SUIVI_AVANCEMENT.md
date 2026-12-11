<!-- Document SUIVI_AVANCEMENT.md du projet S&E. -->
# Suivi d'avancement — Plateforme Suivi-Évaluation (backend)

**Projet :** plateforme de suivi-évaluation ONG — backend `S-E-backend`
**Lot courant :** Module 8 Bénéficiaires, ménages et interventions **finalisé (V62+V63, 2026-12-06)** ; Module 7 Évaluations et recommandations finalisé (V60+V61) ; Module 6 Tableaux de bord et analyses finalisé (V58+V59) ; Module 5 finalisé (V57) ; Module 4 finalisé (V56) ; Module 3 finalisé (V55) ; Module 2 finalisé (V54) ; Module 1 finalisé (V53) ; Module 0 finalisé (V52) ; suite = audits M9-M11 sur demande.
**Dernière mise à jour :** 2026-12-06
**Statut global :** M0-M11 testés/mergés sur main ; durcissement H1-H5 mergé sur main ; Module 0 finalisé (V52) ; **M1 finalisé en V53** ; **M2 finalisé en V54 (théorie du changement, résultats enrichis, workflow soumission/validation/publication, historique, versionnement par copie)** ; **M3 finalisé en V55 (métadonnées enrichies, cibles désagrégées, workflow complet, calculs directionnels, statistiques/agrégats, liens résultats, historique)** ; **M4 finalisé en V56 (collecte terrain, validation serveur des réponses, appareils de synchronisation, pièces jointes réelles M10, import CSV/Excel réel)** ; **M5 finalisé en V57 (suivi d'exécution, workflow d'avancement, variance, actions correctives traçables, missions terrain)** ; M6 finalisé en V58+V59 (tableaux de bord, analyses, profils, filtres, séries, exports) ; **M7 finalisé en V60+V61 (workflow d'évaluation, équipe, critères/questions/méthodes/constats/preuves, suivi réel des recommandations, historique, versions de rapport, exports JSON/CSV/PDF/DOCX)** ; **M8 finalisé en V62+V63 (cycle de vie individus/ménages/inscriptions/interventions, fusion non destructive, historique append-only, comptages uniques, confidentialité nominative/sensible, exports CSV)** ; M9 finalise en V64+V65 ; M10 finalise en V66+V67 ; **M11 finalise en V68 (imports reels, rapports reels, partage explicite, anti-fuite, jobs annulation, garde-fou secrets; async worker/templates avances hors MVP)** ; audits M1, M2, M3 et M4 clos ; **365 tests verts** (verify 2026-12-06).
**Documents de référence :** `Catalogue_API.pdf` v1.1 (67 p.), `Cahier_des_charge.pdf` (62 p.), `docs/cadrage/MODULE_0_CADRAGE.md`.

> Règle de tenue de ce fichier : il est mis à jour **à chaque lot ou changement**, dans le même commit que le code concerné. Un lot n'est marqué `TERMINÉ` que si le code compile, les tests passent et la documentation/OpenAPI est à jour. Un lot sans test n'est jamais marqué terminé.

---

## 1. Légende des statuts

| Statut | Signification |
|---|---|
| `À FAIRE` | Identifié, non commencé. |
| `EN COURS` | Travail engagé, non vérifié. |
| `LIVRÉ` | Produit fourni, en attente de revue/validation. |
| `TESTÉ` | Compile et tests automatisés verts. |
| `TERMINÉ` | Compile, testé, documenté, revu et validé. |
| `BLOQUÉ` | Dépend d'une décision ou d'un élément externe. |
| `HORS LOT` | Identifié, explicitement hors du périmètre courant. |

---

## 2. État global par lot

| Lot | Objet | Statut | Preuve / remarque |
|---|---|---|---|
| E0 | Cadrage, synthèse croisée, matrice de traçabilité, architecture, modèle de données, plan Flyway, plan d'incréments | `TERMINÉ` | Validé le 2026-11-30. `docs/cadrage/MODULE_0_CADRAGE.md`, `docs/adr/*.md`, ce fichier. |
| E1 | Socle technique : POM, profils, Flyway, enveloppe/erreurs, `requestId`, OpenAPI, sécurité de base, health, Testcontainers | `TERMINÉ` | Validé le 2026-11-30 ; commit `e34a266`. `mvn verify` vert (24 tests) + démarrage réel vérifié. |
| E2 | Modèle identité : migrations V2–V14, entités, repositories, seeds, bootstrap admin | `TERMINÉ` | Validé le 2026-11-30 ; commit `836e192`. `mvn verify` vert (43 tests) ; V1–V14 appliquées ; `ddl-auto=validate` ; contraintes, seeds et bootstrap testés. |
| E3 | Login / JWT / refresh rotatif / rate limit / verrouillage / audit auth | `TESTÉ` | Livré le 2026-12-01 : `mvn verify` vert, **80 tests**, ADR-0009 et `docs/security/JWT_KEYS.md`. En attente de revue pour passage en `TERMINÉ`. |
| E4 | Cycle de vie session et mot de passe (`logout`, reset, change, `me`) | `TERMINÉ` | Validé le 2026-12-01 ; commit `5ee7036`. `mvnw verify` vert (**108 tests**), ADR-0010 et ADR-0011, OpenAPI N-09 verrouillé par test. |
| E5 | RBAC + périmètres, refus par défaut, anti-IDOR | `TERMINÉ` | Validé le 2026-12-01 ; commit `cdef99f`. `mvnw verify` vert (**129 tests**), ADR-0012. |
| E6 | Administration utilisateurs / rôles / permissions / affectations | `TERMINÉ` | Validé le 2026-12-01 ; commit `d13330b`. `mvnw verify` vert (**176 tests**), ADR-0013, 15 endpoints livrés. |
| E7 | Audit : consultation, filtres, immuabilité, minimisation | `TERMINÉ` | Validé le 2026-12-01 ; commit `54c2b66`. `mvnw verify` vert (**184 tests**), ADR-0014. |
| E8 | Durcissement et recette du socle | `TESTÉ` | Livrables locaux E8 fournis (inventaire, JaCoCo, ASVS/API Top 10, matrice permissions état réel, runbook backup/restore, garde-fou surefire, référentiels géo read-only). **M0-FINAL 2026-12-05** : révocation immédiate (`sid`), A-12, MFA durcie (TOTP chiffré + codes de secours). **8 arbitrages 2026-12-05** appliqués en V52 (ADMIN strictement technique, masquage M8-V01, audit par organisation, `must_change_password`, secrets, BAIL, délégations P1). 301 tests verts. Résidus acceptés : scan CVE CI, preuve backup/restore, perf smoke, stabilisation verify CI. |
| M1-E0 | Cadrage Projets et programmes | `TESTÉ` | Branche `m1-projets-et-programmes` ; cadrage + ADR-0015 Option A validés par utilisateur 2026-12-02 ; V02-V08 arbitrés par défaut catalogue/CDC. |
| M1-E1 | M1 migrations/entités/permissions socle projet | `TERMINÉ` | Extension additive `projects` V3, tables M1, permissions `project:*`, seeds rôles ; compile OK. |
| M1-E2 | CRUD projet + workflow statut + historique | `TESTÉ` | 13/13 `ProjectIntegrationTest` ; workflow submit/approve/start/return/reject/suspend/resume/close, RG-03, fiche modifiable en `EN_PREPARATION`. |
| M1-E3 | Structure projet (zones, équipe, composantes, activités, calendrier, objectifs, summary) | `TESTÉ` | 5/5 `ProjectStructureIntegrationTest` ; zones hiérarchiques multi-niveaux, filtres, structure complète. |
| M1-E4 | Durcissement, tests E3, OpenAPI baseline, recette | `TESTÉ` | `ProjectStructureIntegrationTest` segmenté ; recette `docs/recette/M1_RECETTE_INVENTAIRE.md` ; IT M1 exécutées avec Docker. |
| M1-E5 | Finalisation M1 : bailleurs, partenaires, workflow, zones, champs projet (V53) | `TESTÉ` | `DonorIntegrationTest` 3/3, `PartnerIntegrationTest` 7/7, projet/structure verts ; suite **315 tests** ; cadrage/recette/SUIVI alignés. |
| M2-E0 | Cadrage M2 cadre logique | `TERMINÉ` | Cadrage + ADR-0016 acceptés (V01-V09). |
| M2-E1 | Migrations/entités/repos/permissions M2 | `TERMINÉ` | V18/V19 + extension additive V54 ; entités Logframe/Result/Assumption/History, repos ; compile OK. |
| M2-E2 | API M2 cadre logique (CRUD, résultats, hypothèses, liens, workflow, versions) | `TERMINÉ` | Endpoints M2 livrés ; `LogframeIntegrationTest` 10/10 PASS Docker. |
| M2-E3 | Théorie du changement, historique, objectifs, recette M2 | `TERMINÉ` | Théorie du changement, historique append-only, liens objectifs M1, export JSON ; recette et cadrage alignés. |
| M2-E4 | Finalisation M2 (V54) : résultats enrichis, workflow complet, versionnement, tests | `TERMINÉ` | V54 ; `LogframeIntegrationTest` 10/10 PASS ; OpenAPI régénéré (277 paths) ; cadrage/ADR/recette/SUIVI alignés. |
| M3-E0 | Cadrage M3 indicateurs/cibles/réalisations | `TESTÉ` | Cadrage + ADR-0017 créés. |
| M3-E1 | Migrations/entités/repos/permissions M3 | `TESTÉ` | V20/V21, entités Indicator/Target/Disaggregation/Realisation, repos ; compile OK. |
| M3-E2 | API indicateurs/cibles/désagrégations/réalisations/performance | `TESTÉ` | Endpoints M3, RBAC/scope/audit, contrôle chevauchement cibles, workflow réalisation, performance/history/export json ; compile OK, `IndicatorIntegrationTest` 1/1 PASS Docker. |
| M3-E3 | Recette M3 | `TESTÉ` | Recette `docs/recette/M3_RECETTE_INVENTAIRE.md` ; résidus export csv/xlsx/pdf, N-09, tests négatifs. |
| M3-FINAL | Finalisation M3 (V55) : métadonnées, cibles désagrégées, workflow, calculs, statistiques, liens résultats | `TERMINÉ` | V55 additive ; `IndicatorIntegrationTest` 15/15 PASS ; `mvnw verify` **328 tests verts** ; OpenAPI régénéré (281 paths, 418 schémas) ; cadrage/ADR/recette/SUIVI alignés. |
| M4-E0 | Cadrage M4 formulaires/collecte/sync | `TESTÉ` | Branche `m4-formulaires-collecte-sync` ; cadrage + ADR-0018. |
| M4-E1 | Migrations/entités/repos/permissions M4 | `TERMINÉ` | V22/V23, entités collection (forms/submissions/sync/attachments), repos ; V56 additive en finalisation. |
| M4-E2 | API formulaires M4 | `TERMINÉ` | CRUD formulaires, questions (types/options/obligatoires/conditions/sections/ordre), validate/publish/versions/offline-package, RBAC/audit. |
| M4-E3 | API soumissions/workflow M4 | `TERMINÉ` | CRUD/list/detail, métadonnées agent/zone/date/répondant/bénéficiaire, draft/submit/validate-supervisor/validate/reject/request-correction/corrections/history, validation serveur, rejet non terminal. |
| M4-E4 | Sync/attachments/imports M4 | `TERMINÉ` | Sync avec appareils propriétaires et receipts rejouables ; pièces jointes réelles (M10, fragments, SHA-256, download, nettoyage) ; import CSV/XLSX/XLS réel avec erreurs par ligne. |
| M4-E5 | Tests intégration et recette M4 | `TERMINÉ` | `CollectionIntegrationTest` **19/19 PASS** Docker ; recette `docs/recette/M4_RECETTE_INVENTAIRE.md`. |
| M4-FINAL | Finalisation M4 (V56) : collecte terrain, validation serveur, appareils, pièces jointes, import réel | `TERMINÉ` | V56 additive ; `CollectionIntegrationTest` 19/19 ; `mvnw verify` **334 tests verts** ; OpenAPI régénéré (**286 paths, 423 schémas**) ; cadrage/ADR-0018/recette/SUIVI alignés. |
| M5-E0 | Cadrage M5 suivi exécution/actions correctives | `TESTÉ` | Branche `m5-suivi-execution-actions-correctives` ; cadrage + ADR-0019 (M5-V01..V05 validés). |
| M5-E1 | Migrations/entités/repos/permissions M5 | `TESTÉ` | V24/V25, entités/repos, permissions, alignement statut activité PLANIFIEE ; compile OK. |
| M5-E2 | API M5 execution/progress/actions correctives | `TESTÉ` | Endpoints Catalogue §6 (execution, progress, validate, timeline, overdue, variance, corrective-actions CRUD/workflow). `ExecutionIntegrationTest` 1/1 PASS (Docker/Testcontainers). Correctifs: mapping JSONB `@JdbcTypeCode(SqlTypes.JSON)`, validation accepte DRAFT/SUBMITTED. |
| M5-E3 | Recette/inventaire M5 + tests négatifs/RBAC | `TESTÉ` | `ExecutionIntegrationTest` 7/7 PASS (flux, RBAC progress/corrective, scope inter-org, validation 400, version corrective). Version corrective `POST /progress/{id}/corrective` ajoutée. Overdue optimisé par projets accessibles. OpenAPI M5 annotée (réponses + schémas DTO clés). Postman M5 commité. Recette `docs/recette/M5_RECETTE_INVENTAIRE.md`. |
| M5-FINAL | Finalisation M5 (V57) : suivi d'exécution, avancement, variance, actions correctives, missions terrain | `TERMINÉ` | V57 additive ; `ExecutionIntegrationTest` 16/16 ; `mvnw verify` **340 tests verts** ; OpenAPI régénéré (**291 paths, 432 schémas**) ; cadrage/ADR-0019/recette/SUIVI alignés. |
| E9 (P1) | Compléments : invitations, appareils, MFA, délégations, sessions avancées | `HORS LOT` du socle | Dépend de E8 et de B-11. |
| M6-E0 | Cadrage M6 tableaux de bord et analyses | `TERMINÉ` | Cadrage + ADR-0020 alignés sur les modules livrés (M1/M3/M5/M7/M8/M9). |
| M6-E1 | Migrations/entités/repos/permissions M6 | `TERMINÉ` | V26 `dashboard_export_jobs`, V27 permissions `dashboard:*`, V58 additive (4 permissions transverses, mappings, 13 index), V59 complément des mappings de profils. |
| M6-E2 | API M6 dashboards/exports | `TERMINÉ` | Endpoints overview/portfolio/project/indicators/activities/beneficiaries/risks/evaluations/geography/zones/periods/series/breakdown/filters/me/budget/trends/export. Agrégats réels M1/M3/M5/M7/M8/M9, budgets prévu/engagé/dépensé, périmètre et profils, `NOT_AVAILABLE` ciblé. |
| M6-E3 | Recette M6 | `TERMINÉ` | `DashboardIntegrationTest` 9/9 PASS (données contrôlées, séries, zones, profils, RBAC, périmètres, exports) ; `RbacSeedInvariantsTest` 4/4 PASS. |
| M6-FINAL | Finalisation M6 (V58+V59) : tableaux de bord, analyses, profils, filtres, séries, exports | `TERMINÉ` | V58/V59 additives ; `DashboardIntegrationTest` 9/9 ; `mvnw verify` vert ; OpenAPI régénéré ; cadrage/ADR-0020/recette/SUIVI alignés. |
| M7-E0 | Cadrage M7 évaluations et recommandations | `TERMINÉ` | Cadrage + ADR-0021 (M7-V01..V07) alignés sur le module livré : workflow d'évaluation, équipe, suivi des recommandations, rapport versionné, exports réels. |
| M7-E1 | Migrations/entités/repos/permissions M7 | `TERMINÉ` | V28/V29 (socle) + V60 additive (évaluation, `evaluation_evaluators`, `evaluation_history`, `evaluation_report_versions`, critères/questions/méthodes/constats/preuves/recommandations, index et contraintes) + V61 (permissions complémentaires et mappings opérationnels). |
| M7-E2 | API M7 évaluations/recommandations | `TERMINÉ` | Workflow `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED` (+ `start`/`reject`), équipe d'évaluateurs, CRUD critères/questions/méthodes/constats/preuves, recommandations `OPEN -> IN_PROGRESS -> IMPLEMENTED -> VERIFIED -> CLOSED` (+ `CANCELLED`), rapport, historique, versions, périmètres et exports. |
| M7-E3 | Tests/recette M7 | `TERMINÉ` | `EvaluationIntegrationTest` **8/8 PASS** (workflow, validations, évaluateurs, suivi recommandations, transitions, questions/types, RBAC/périmètre, constat croisé) ; recette `docs/recette/M7_RECETTE_INVENTAIRE.md`. |
| M7-FINAL | Finalisation M7 (V60+V61) : planification, réalisation, validation, publication, suivi des recommandations, exports PDF/Word | `TERMINÉ` | V60/V61 additives ; `EvaluationIntegrationTest` 8/8 ; `mvnw verify` **352 tests verts** ; OpenAPI régénéré (**314 paths, 467 schémas**) ; cadrage/ADR-0021/recette/SUIVI alignés. |
| M8-E0 | Cadrage M8 bénéficiaires, ménages et interventions | `TERMINÉ` | Cadrage + ADR-0022 (M8-V01..V06) alignés sur le module finalisé : cycle de vie, fusion non destructive, historique append-only, comptages uniques et confidentialité. |
| M8-E1 | Migrations/entités/repos/permissions M8 | `TERMINÉ` | V30/V31 (socle) + **V62** additive (statuts, âge/vulnérabilité, chef de ménage, zones/responsables d’intervention, workflow, doublons, `beneficiary_history`, index, triggers append-only) + **V63** (12 permissions complémentaires, mappings DIR/COORD/CP/SE/SUP/AGENT, garde-fou ADMIN). |
| M8-E2 | API M8 bénéficiaires/ménages/interventions | `TERMINÉ` | Individus (CRUD, statut, recherche, chronologie, historique), ménages (CRUD, membres, scission, transfert, lignage), inscriptions projet multi-projets, interventions `DRAFT -> SUBMITTED -> VALIDATED` (+ `REJECTED`), doublons/signalement/fusion, statistiques uniques et exports CSV masqués. |
| M8-E3 | Tests/recette M8 | `TERMINÉ` | `BeneficiaryIntegrationTest` **7/7 PASS** (cycle complet/comptage, doublons+fusion non destructive, signalement/fusion directe, workflow, permissions/périmètre/masquage, exports, scission/transfert) ; recette `docs/recette/M8_RECETTE_INVENTAIRE.md`. |
| 2026-12-06 | M9-FINAL | Finalisation M9 (V64+V65) : cycle de vie complet du risque (identification -> evaluation -> mesures -> suivi -> residuel -> close/reopen), historique append-only `risk_history`, heatmap 5x5, RBAC complementaire | `TERMINE` | V64 additive (risques: origine/zone/date identification/cloture/residuel/version ; assessments: type/previous/next ; mitigations: budget/progression/outcome/verification ; updates: progression ; `risk_history` + triggers immuables + index) ; V65 additive (permissions `risk:history:read`, `risk:status:update`, `risk:verify_mitigation`, `risk:assess_residual`, mappings DIR/COORD/CP/SE/SUP, ADMIN exclu) ; `RiskIntegrationTest` **7/7 PASS** (criticite fixe P*I 1-5, historique lifecycle, residuel, cycle mesure PLANNED->IN_PROGRESS->DONE->verification, transitions controlees, heatmap, RBAC/scope) ; `mvnw verify` **BUILD SUCCESS, 359 tests verts** ; Flyway V63->**V65** ; OpenAPI regenere (**332 paths, 486 schemas**) ; cadrage M9/ADR-0023/recette M9 et ce suivi aligns. Ecarts assumes : echelle fixe (non configurable), residuel sans FK dure vers risque, preuve UUID souple M10, notifications/PDF hors perimetre. | Agent |
| M8-FINAL | Finalisation M8 (V62+V63) : cycle de vie, fusion, historique, comptages, confidentialité, exports | `TERMINÉ` | V62/V63 additives ; `BeneficiaryIntegrationTest` 7/7 ; `mvnw verify` **354 tests verts** ; OpenAPI régénéré (**329 paths, 484 schémas**) ; cadrage/ADR-0022/recette/SUIVI alignés. |
| M9-FINAL | Finalisation M9 (V64+V65) : cycle de vie complet du risque (identification -> evaluation -> mesures -> suivi -> residuel -> close/reopen), historique append-only `risk_history`, heatmap 5x5, RBAC complementaire | `TERMINE` | V64 additive (risques: origine/zone/date identification/cloture/residuel/version ; assessments: type/previous/next ; mitigations: budget/progression/outcome/verification ; updates: progression ; `risk_history` + triggers immuables + index) ; V65 additive (permissions `risk:history:read`, `risk:status:update`, `risk:verify_mitigation`, `risk:assess_residual`, mappings DIR/COORD/CP/SE/SUP, ADMIN exclu) ; `RiskIntegrationTest` **7/7 PASS** (criticite fixe P*I 1-5, historique lifecycle, residuel, cycle mesure PLANNED->IN_PROGRESS->DONE->verification, transitions controlees, heatmap, RBAC/scope) ; `mvnw verify` **BUILD SUCCESS, 359 tests verts** ; Flyway V63->**V65** ; OpenAPI regenere (**332 paths, 486 schemas**) ; cadrage M9/ADR-0023/recette M9 et ce suivi aligns. Ecarts assumes : echelle fixe (non configurable), residuel sans FK dure vers risque, preuve UUID souple M10, notifications/PDF hors perimetre. | Agent |
| M9-E0 | Cadrage M9 risques et mesures d’atténuation | `TESTÉ` | Cadrage + ADR-0023 (M9-V01..V06 validés). |
| M9-E1 | Migrations/entités/repos/permissions M9 | `TESTÉ` | V32/V33, entités/repos risques/évaluations/mesures ; compile OK. |
| M9-E2 | API M9 risques/mitigations/heatmap | `TESTÉ` | Endpoints Catalogue §10 MVP ; compile OK. |
| M9-E3 | Tests/recette M9 | `TESTÉ` | `RiskIntegrationTest` 1/1 PASS (Docker/Testcontainers) ; recette `docs/recette/M9_RECETTE_INVENTAIRE.md`. |
| M10-E0 | Cadrage M10 gestion documentaire | `TESTÉ` | Cadrage + ADR-0024 acceptés (M10-V01..V06 validés) ; mergé sur main. |
| M10-E1 | Migrations/entités/repos/permissions M10 | `TESTÉ` | V34/V35, entités/repos document/document_versions/download_tokens, permissions `document:*` ; compile OK ; mergé sur main. |
| M10-E2 | API M10 gestion documentaire MVP | `TESTÉ` | Endpoints Catalogue §11 MVP ; compile OK ; mergé sur main. |
| M10-E3 | Tests/recette M10 | `TESTÉ` | `DocumentIntegrationTest` 1/1 PASS (Docker/Testcontainers) ; recette `docs/recette/M10_RECETTE_INVENTAIRE.md` ; mergé sur main. |
| M10-FINAL | Finalisation M10 (V66+V67) : service documentaire prive/securise/versionne/reutilisable | `TERMINE` | V66 additive (`documents.organization_id`/`antivirus_status`/`storage_provider`, contraintes, index) ; V67 additive (`document:preview` + mappings operationnels DIR/COORD/CP/SE/SUP/AGENT, ADMIN exclu conformement V52) ; service durci (MIME/extension coherents, nom fichier securise, SHA-256 serveur, reprise upload append+offset, finalisation atomique, tokens courts download/preview, controle organisation/projet/proprietaire/confidentialite/suppression logique/archivage/restauration, antivirus hook NoOp explicite non prod) ; endpoints history + compare versions metadata ; `DocumentIntegrationTest` **8/8 PASS** (lifecycle, versioning+compare, mauvais type/MIME/taille, hash corrompu/fichier manquant, token inconnu, RBAC, hors perimetre, anti-fuite org) ; `mvnw clean verify` **BUILD SUCCESS, 363 tests verts** ; Flyway V65->**V67** ; OpenAPI regenere (**332 paths, 487 schemas**) ; cadrage/ADR-0024/recette/SUIVI alignes. Ecarts assumes : antivirus NoOp par defaut (scan reel externe requis en prod), stockage local prive (S3/MinIO via abstraction), OCR/full-text/DLP hors perimetre. | Agent |
| M11-E0 | Cadrage services transversaux (reporting/imports/exports/paramètres) | `TESTÉ` | Cadrage + ADR-0025 acceptés (M11-V01..V06 validés) ; mergé sur main. |
| M11-E1 | Migrations/entités/repos/permissions M11 | `TESTÉ` | V36/V37, entités/repos settings/preferences/reports/imports, permissions M11 ; compile OK ; mergé sur main. |
| M11-E2 | API M11 services transversaux MVP | `TESTÉ` | Endpoints Catalogue §12 MVP ; compatibilité stub M4 import status retiré ; compile OK ; mergé sur main. |
| M11-E3 | Tests/recette M11 | `TESTÉ` | `TransversalIntegrationTest` 1/1 PASS (Docker/Testcontainers) ; recette `docs/recette/M11_RECETTE_INVENTAIRE.md` ; mergé sur main. |
| M11-FINAL | Finalisation M11 (V68 + code) : imports reels, rapports reels, securite/perimetre, partage explicite, annulation, garde-fou secrets | `TERMINE` | V68 additive (jobs organisation/sha/progression/annulation/resultat + tables `report_shares`/`report_share_audit` + permissions report:share/import:cancel/report:cancel sans ADMIN) ; imports CSV/XLSX/XLS reels avec erreurs par ligne + idempotence SHA-256+type+demandeur + persistance metier (geo/projets/beneficiaires/indicateurs, cle indicateur projet+code obligatoire) ; rapports reels depuis donnees metier (PROJECT/INDICATORS/REALISATIONS/BENEFICIARIES/RISKS/ACTIVITIES/EVALUATIONS) en JSON/CSV/XLSX/PDF simples, workflow DRAFT->IN_REVIEW->APPROVED/REJECTED->PUBLISHED ; anti-fuite inter-org/proprietaire/partage (404) ; partage explicite rapport (user/role stocke, resolution utilisateur effective), revocation/expiration/historique, BAIL seulement partage explicite rapport precis ; annulation jobs non termines ; preferences notifications sans livraison reelle ; secrets interdits en settings ; tests `TransversalIntegrationTest` 6/6 + `M11TransversalFinalizationIntegrationTest` 2/2 ; `mvnw clean verify` **BUILD SUCCESS, 365 tests verts** ; OpenAPI regeneree (**337 paths, 492 schemas**). | Agent |
| H1 | Durcissement transversal RBAC/scope/confidentialité (M10/M11) | `TESTÉ` | Mergé sur main ; tests négatifs 403/404/confidentialité `DocumentIntegrationTest`/`TransversalIntegrationTest` (7 tests PASS). |
| H2 | Durcissement transversal RBAC/scope (M8/M9) | `TESTÉ` | Mergé sur main ; tests négatifs 403/404 `BeneficiaryIntegrationTest`/`RiskIntegrationTest` (13 tests PASS cumulés H1+H2). |
| H3 | OpenAPI N-09 M10/M11 | `TESTÉ` | Mergé sur main ; annotations Operation/ApiResponses/descriptions ajoutées sur contrôleurs M10/M11 ; compile OK. |
| H4 | Risk-matrix M9 branchée sur settings M11 | `TESTÉ` | Mergé sur main ; `RiskService` lit `organization_settings.risk-matrix` (fallback seuils MVP) ; compile OK + `RiskIntegrationTest`/`TransversalIntegrationTest` PASS. |
| H5 | Tests négatifs RBAC M1/M3/M4/M6/M7 | `TESTÉ` | Mergé sur main ; 403 sans permission ajoutés sur projets/indicateurs/formulaires/dashboards/évaluations ; tests ciblés PASS. |
| H6 | Tests négatifs RBAC M2/M5 | `TESTÉ` | Branche `hardening-residuals` ; 403 sans permission ajoutés sur logframe/execution ; tests ciblés PASS. |
| H7 | Durcissement imports M11 | `TESTÉ` | Branche `hardening-residuals` ; validation en-têtes CSV par type (projects/beneficiaries/indicators) + rapport erreurs ; `TransversalIntegrationTest` PASS. |
| A2.1 | CRUD référentiels géographiques (regions/departments/communes/villages) | `LIVRÉ` | POST/PATCH ajoutés (`reference:manage`), service commande + DTOs ; compile OK ; test intégration non exécuté (Docker indisponible dans session). |
| A2.2 | Partenaires liés aux projets | `LIVRÉ` | V38 partners/project_partners + endpoints CRUD partenaires et liens projet (GET/PUT/POST/DELETE) ; compile OK ; test non exécuté (Docker indisponible). |
| A2.4 | Cycle de vie formulaires (archive/expire/reactivate/status) | `LIVRÉ` | V39 `expires_at/lifecycle_reason`, endpoints A2.4 ajoutés ; sync refuse en CONFLICT les soumissions offline pour formulaire expiré (MVP) ; compile OK ; CollectionIntegrationTest PASS. |
| A2.3 | Activités : cancel/complete, progress-method, poids, jalons (A2.3) | `LIVRÉ` | V40 milestones/progress_method/weight/cancel fields ; endpoints complete/cancel/progress-method + milestones CRUD/complete ; compile OK ; test d'intégration dédié ProjectIntegrationTest PASS. |
| A2.8 | Scission ménage / transfert membre / lignage (A2.8) | `LIVRÉ` | V41 household_lineage ; endpoints split/transfer-member/lineage ; compile OK ; test d'intégration BeneficiaryIntegrationTest PASS. |
| A2.9 | CRUD éléments d'évaluation + recommandations transversales (A2.9) | `LIVRÉ` | GET/PATCH/DELETE questions/methods/findings/evidence ; GET /recommendations transversal (projectId requis, scope) ; compile OK ; test d'intégration EvaluationIntegrationTest PASS. |
| A1.5 | Planification des missions agent (A1.5) | `LIVRÉ` | V42 field_missions + CRUD minimal (liste projet, détail, création, MAJ, statut) ; RBAC `project:manage_structure/read` (HYPOTHÈSE) ; compile OK ; test d'intégration ExecutionIntegrationTest PASS. |
| A1.1 | Mappings formule indicateur (annexe) | `PARTIEL` | Mapping/version/freeze/feed déjà livrés en M2 ; compléments contrat fin à valider sur CDC/PDF.
| A1.3 | Parcours post-soumission/review/notifications | `PARTIEL` | Workflow soumission/validation/rejet M4 livré ; notifications réelles hors MVP (M11 prefs seulement).
| A1.4 | Consultation pieces jointes/reprise upload | `PARTIEL` | M10 finalise (metadonnees, download/preview URL tokenisees, finalize, historique/compare versions, reprise append+offset, abort/upload-status, controle MIME/hash/organisation) ; scan antivirus reel et stockage S3/MinIO restent a brancher en production. |
| A1.6 | Idempotence générale/offline | `PARTIEL` | Idempotence sync M4 (clientUuid) + import jobs M11 ; généralisation hors périmètre MVP.
| A3-A5 | Priorité P2 / harmonisation / décisions | `CADRÉ (À VALIDER)` | `docs/cadrage/A3_A5_DECISIONS_A_VALIDER.md` ; smoke+postman MVP ajoutés (`docs/recette/*`) ; décisions métier/infra requises pour clôture définitive. |
| M0-AUDIT | Audit transversal M0 : permissions manquantes, endpoints sans test, OpenAPI, docs | `TESTÉ` | `mvnw verify` vert **250 tests** ; V49 seeds `project:manage`/`user:manage` ; 7 tests A1.2/A1.7 ; OpenAPI régénéré (252 paths) ; README/ARCHITECTURE alignés ; voir §3.10. |
| M1-AUDIT | Audit M1 projets/programmes : périmètre partenaires, couverture tests | `TESTÉ` | Correction IDOR partages projet (ScopeGuard) + 8 tests partners/budget ; `mvnw verify` vert **258 tests** ; voir §3.11. |
| M2-AUDIT | Audit M2 cadre logique : couverture endpoints, périmètre, docs | `TESTÉ` | 18/18 endpoints protégés, ScopeGuard complet ; +3 tests (6/6) couvrant les 7 endpoints non testés, 403 isolés et 404 périmètre ; recette et cadrage M0 alignés ; `mvnw verify` vert **261 tests** ; voir §3.12. |
| M3-AUDIT | Audit M3 indicateurs/cibles/réalisations : périmètre projet des listes, couverture, docs | `TESTÉ` | 19/19 endpoints protégés ; correction périmètre des listes `GET /indicators` + `GET /projects` (M3-A1, transverse M1-A7) ; +5 tests (Indicator 2→6, Project 8→9) ; note `indicator:manage`/`target:manage` alignée ; recette M3 actualisée ; `mvnw verify` vert **266 tests** ; voir §3.13. |
| M4-AUDIT | Audit M4 formulaires/collecte/sync : fuites multi-tenant des listes, oracles clientUuid, IDOR sync/status et attachments | `TESTÉ` | 32/32 endpoints protégés ; corrections M4-A1..A5 (listes `GET /forms`+`GET /submissions` multi-tenant, oracle création, `serverId` sync, `sync/status` IDOR, propriétaire attachments) ; migration **V50** (`sync_receipts.project_id`) ; +9 tests (Collection 4→13) ; note `form:manage`/`submission:validate_n1/n2` alignée ; `mvnw verify` vert **275 tests** ; voir §3.14. |

---

## 3. Travaux réalisés

### 3.1 Livrables

| Livrable | Emplacement | Statut |
|---|---|---|
| Synthèse croisée chapitres 0 et 1 | `docs/cadrage/MODULE_0_CADRAGE.md` §1 | `TERMINÉ` |
| Matrice de traçabilité (C, A, U, D, X) | `docs/cadrage/MODULE_0_CADRAGE.md` §2 | `TERMINÉ` |
| Matrice de permissions indicative | `docs/cadrage/MODULE_0_CADRAGE.md` §3 | `LIVRÉ` — non signée métier |
| Ambiguïtés et décisions B-01 à B-14 | `docs/cadrage/MODULE_0_CADRAGE.md` §4 | `TERMINÉ` — validées le 2026-11-30 |
| Architecture modulaire et arborescence cible | `docs/cadrage/MODULE_0_CADRAGE.md` §5 | `TERMINÉ` |
| Modèle de données initial | `docs/cadrage/MODULE_0_CADRAGE.md` §6 | `TERMINÉ` |
| Plan des migrations Flyway V1–V14 | `docs/cadrage/MODULE_0_CADRAGE.md` §7 | `TERMINÉ` |
| Plan des incréments E0–E9 | `docs/cadrage/MODULE_0_CADRAGE.md` §8 | `TERMINÉ` |
| Stratégie de tests | `docs/cadrage/MODULE_0_CADRAGE.md` §9 | `TERMINÉ` |
| ADR courts (choix structurants) | `docs/adr/ADR-0001` à `ADR-0014` | `TERMINÉ` — statut « Accepté » |
| Génération, stockage et rotation des clés JWT | `docs/security/JWT_KEYS.md` | `TERMINÉ` |
| Suivi d'avancement | `SUIVI_AVANCEMENT.md` | `TERMINÉ` |
| POM nettoyé (PostgreSQL, Testcontainers, Argon2, mail ; GraphQL/Lombok retirés) | `pom.xml` | `TESTÉ` |
| Configuration par profils + `.env.example` | `src/main/resources/application*.yml`, `.env.example` | `TESTÉ` |
| Migration V1 et validation du schéma | `src/main/resources/db/migration/V1__create_organizations.sql` | `TESTÉ` |
| Enveloppe, pagination/tri, erreurs RFC 9457 | `com/ong/se/common/api`, `common/error`, `common/web` | `TESTÉ` |
| Sécurité de base, CORS, OpenAPI, health | `com/ong/se/common/security`, `common/config`, `com/ong/se/health` | `TESTÉ` |
| Tests unitaires et d'intégration Testcontainers | `src/test/java` | `TESTÉ` — 80 tests verts (E1+E2+E3) |
| Migrations V2–V14 (géographie, projets, identité, RBAC, sessions, audit, seeds, index) | `src/main/resources/db/migration` | `TESTÉ` — 14 migrations appliquées |
| Entités JPA et repositories par feature | `com/ong/se/{organization,reference,project,identity,audit}` | `TESTÉ` — mapping validé par Hibernate |
| Seeds permissions/rôles système | `V12__seed_permissions.sql`, `V13__seed_system_roles.sql` | `TESTÉ` — 23 permissions, 9 rôles, 70 liens |
| Bootstrap admin idempotent (Argon2id, mot de passe temporaire, audit) | `com/ong/se/identity/infrastructure/bootstrap` | `TESTÉ` — création, idempotence, refus mot de passe court |
| Tests E2 (migrations, contraintes, seeds, mapping, bootstrap) | `src/test/java/com/ong/se/persistence`, `identity` | `TESTÉ` — 19 tests E2 |
| Chaîne JWT RS256 (clés, encodeur/décodeur, `kid`, filtre) | `com/ong/se/common/security` | `TESTÉ` |
| Endpoints `POST /auth/login` et `POST /auth/refresh` | `com/ong/se/identity/api`, `identity/application` | `TESTÉ` |
| Rate limiting, hachage de jetons, audit d'authentification | `InMemoryRateLimiter`, `TokenHasher`, `AuditService` | `TESTÉ` |
| Tests E3 (JWT, clés, rate limiter, hash, login, refresh) | `src/test/java/com/ong/se/{common/security,identity}` | `TESTÉ` — 37 tests E3 |
| ADR-0009 (rate limiting en mémoire) et guide des clés JWT | `docs/adr`, `docs/security` | `TERMINÉ` |

| Consultation audit `GET /api/v1/audit`, `GET /api/v1/audit/{eventId}` | `com/ong/se/identity/api/AuditController.java`, `audit/*`, `identity/api/dto/AuditEvent*.java` | `TESTÉ` |
| Tests E7 (audit consultation, filtres, RBAC, OpenAPI) | `src/test/java/com/ong/se/identity/AuditIntegrationTest.java` | `TESTÉ` — 7 tests E7 |
| ADR-0014 (consultation du journal d'audit) | `docs/adr/ADR-0014-consultation-journal-audit.md` | `TERMINÉ` |

### 3.2 Constats sur l'environnement et le dépôt existant

| Élément | Constat | Conséquence |
|---|---|---|
| Java | OpenJDK/Microsoft JDK 21.0.12 présent ; `JAVA_HOME` requis pour le wrapper. | Conforme à l'exigence Java 21. |
| Maven | Wrapper Maven 3.10.2. | Conforme. |
| Compilation | `mvnw compile` réussit. | Base saine. |
| Tests | `mvnw verify` vert : **80 tests** (24 E1 + 19 E2 + 37 E3), dont intégration Testcontainers PostgreSQL 18.4 avec conteneur singleton. | E1/E2/E3 vérifiés. |
| PostgreSQL | PostgreSQL 18.4 installé, service `postgresql-x64-18` démarré ; version 18.4 utilisée aussi dans Testcontainers. | Version cible : PostgreSQL 18.4. |
| Docker | Démon Docker 29.7.2 vérifié ; image `postgres:18.4-alpine` utilisée par les tests. | Testcontainers opérationnel. |
| Git | Dépôt initialisé sur `main` le 2026-11-30 ; commits E0, E1 et E2. | Règle « même commit » applicable. |
| POM | Spring Boot 4.2.0, starters modulaires, Springdoc 3.2.1 ; driver PostgreSQL, Flyway PostgreSQL, Testcontainers 2.0.5, BouncyCastle 1.80, mail, configuration-processor ; GraphQL codegen et Lombok retirés. | E1 propre. |
| Package | `com.ong.se` ; application `SeBackendApplication`. | B-14 appliquée. |
| Configuration | `application.yml`, `application-local.yml`, `application-test.yml` ; `.env.example` sans secret. | E1 livré. |
| Migrations | V1–V14 appliquées sur base vide, validées par `ddl-auto=validate`. | E2 vérifié. |
| Bootstrap | Désactivé par défaut ; activable par `BOOTSTRAP_*`, idempotent, Argon2id, audit sans secret. | E2 vérifié. |

### 3.3 E1 — Socle technique livré

| Élément | Contenu |
|---|---|
| POM | Spring Boot 4.2.0, Java 21 ; PostgreSQL, Flyway + module PostgreSQL, Testcontainers 2.0.5 (`testcontainers-postgresql`, `testcontainers-junit-jupiter`), `spring-boot-testcontainers`, BouncyCastle 1.80, Spring Mail ; plugin GraphQL et Lombok supprimés. |
| Configuration | `application.yml` (commune), `application-local.yml`, `application-test.yml` ; variables `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_POOL_SIZE`, `SERVER_PORT`, `CORS_ALLOWED_ORIGINS` ; `.env.example` fourni. |
| Flyway | `V1__create_organizations.sql` ; `ddl-auto=validate`, `clean-disabled=true`, nommage validé, aucune donnée réelle. |
| API commune | `ApiResponse`/`PageResponse`/`PageMeta`, `PageRequestFactory` (page 0, taille 20, plafond 100), `SortWhitelist` (liste blanche, 400 sinon), `ApiResponseFactory` avec horloge UTC. |
| Erreurs | `ErrorCode`, `ApiException` et sous-types, `FieldErrorItem`, `ProblemDetailsFactory`, `ProblemDetailsWriter`, `GlobalExceptionHandler` (RFC 9457, `code`, `requestId`, `timestamp`, `fieldErrors`). |
| Traçabilité | `RequestContextFilter` (`X-Request-Id`, `X-Correlation-Id` sûr, MDC, nettoyage en fin de requête), horodatage ISO-8601 UTC. |
| Sécurité | Chaîne sans état, refus par défaut, `formLogin`/`httpBasic`/`logout` désactivés, CSRF désactivé conformément à B-05, CORS restrictif par configuration, entry point 401 et access denied 403 en `application/problem+json`, actuator hors santé refusé. |
| OpenAPI | `OpenAPI` avec titre, version, serveur et schéma `bearerAuth` ; `/v3/api-docs` et Swagger UI publics. |
| Santé | `GET /api/v1/health` public, enveloppe `data`/`meta`, sans donnée sensible ; actuator `health` exposé. |
| Tests | 24 tests verts : `PageRequestFactoryTest` (5), `ProblemDetailsFactoryTest` (2), `RequestContextFilterTest` (4), `SortWhitelistTest` (6), `HealthControllerIntegrationTest` (4), `SeBackendApplicationTests` (3). |

**Preuves d'exécution (2026-11-30) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, 24 tests, 0 échec, 0 erreur. |
| `POST`/`GET` health réel (jar + PostgreSQL conteneurisé) | `200` avec `data.status=UP`, `meta.requestId`, `meta.timestamp`. |
| `GET /api/v1/users` sans jeton | `401`, `application/problem+json`, `code=UNAUTHENTICATED`, `requestId` présent. |
| `GET /v3/api-docs` | `200`, schéma OpenAPI généré. |
| Flyway sur base vide | V1 `create organizations`, `success=t`. |

**Points volontairement reportés :**

- JWT, refresh token, rate limiting et verrouillage : E3–E4 (le socle E1 refuse déjà tout accès non authentifié).
- Entités, migrations V2–V14, seeds et bootstrap admin : E2.
- Audit applicatif et consultation : E7.
- Adaptations Spring Boot 4 / Spring Security 7 / Jackson 3 : validées par compilation et tests ; le bean filtre est nommé `apiRequestContextFilter` pour éviter la collision avec le bean `requestContextFilter` de Spring Boot.

### 3.4 E2 — Modèle identité, RBAC et données de référence

| Élément | Contenu |
|---|---|
| Migrations | `V2` géographie normalisée ; `V3` ancre `projects` ; `V4` `users` ; `V5` `roles`/`permissions`/`role_permissions` ; `V6` `user_role_assignments` ; `V7` `auth_sessions`/`refresh_tokens` ; `V8` `password_reset_tokens` ; `V9` `login_attempts` ; `V10` `audit_events` ; `V11` triggers append-only ; `V12` seeds permissions ; `V13` seeds rôles ; `V14` index et contraintes. |
| Entités / repositories | `organization`, `reference` (région→département→commune→village), `project.ProjectRef`, `identity` (User, Role, Permission, UserRoleAssignment, AuthSession, RefreshToken, PasswordResetToken, LoginAttempt), `audit.AuditEvent` ; repositories Spring Data par feature. |
| Contraintes clés | email unique et minuscule ; unicité d'affectation `NULLS NOT DISTINCT` ; au plus un niveau géographique par affectation ; `token_hash` unique et hexadécimal ; `expires_at > created_at` ; audit immuable (UPDATE/DELETE/TRUNCATE refusés). |
| Seeds | 23 permissions du socle ; 9 rôles `ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL` ; 70 liens rôle-permission. Les droits ambigus du cadrage (`DIR`/`audit:read`, `BAIL`/`project:read_metadata`) restent **non accordés par défaut**. |
| Bootstrap admin | Activation par `BOOTSTRAP_ENABLED` + variables `BOOTSTRAP_*` ; idempotent ; Argon2id ; mot de passe temporaire (`must_change_password=true`) ; audit `BOOTSTRAP_ADMIN_CREATED` sans email, mot de passe ni hash. |
| Configuration | `app.bootstrap.*` dans `application.yml`, désactivé en `test` ; `.env.example` documente les variables sans secret réel. |
| Aucun endpoint métier | E2 reste un lot de modèle et de données ; les endpoints d'authentification arrivent en E3/E4, le RBAC effectif en E5. |

**Preuves d'exécution (2026-11-30) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **43 tests**, 0 échec, 0 erreur. |
| Migrations base vide | V1→V14 appliquées, version courante `14`, 14 entrées d'historique. |
| Validation du schéma | `ddl-auto=validate` passe au démarrage de tous les contextes de test. |
| Contraintes | Doublon email, email non minuscule, doublon d'affectation avec `NULL`, zone multiple, doublon de `token_hash`, UPDATE/DELETE d'audit : tous refusés. |
| Seeds | 23 permissions, 9 rôles, 70 liens ; matrice vérifiée côté SQL et côté `@ManyToMany`. |
| Bootstrap | Compte créé avec hash Argon2id, `must_change_password=true`, rôle `ADMIN`, audit sans secret ; second appel idempotent ; mot de passe court refusé sans fuite dans le message. |

**Points volontairement reportés :**

- Authentification (login, JWT RS256, refresh rotatif, rate limiting, verrouillage) : E3.
- Résolution effective des permissions et des périmètres, anti-IDOR : E5.
- CRUD d'administration et invariants (dernier administrateur) : E6.
- Consultation et filtres d'audit : E7.
- Validation métier de la matrice de permissions et des droits ambigus : avant signature de la recette (E8).

### 3.5 E3 — Authentification (login, JWT, refresh, rate limit, verrouillage, audit)

Contrat appliqué d'après `Catalogue_API.pdf` p. 5 (requêtes) et p. 7 (réponse) : aucun champ n'a été inventé.

| Élément | Contenu |
|---|---|
| Endpoints | `POST /api/v1/auth/login` (`{email, password, deviceInfo{deviceId,label}}`) et `POST /api/v1/auth/refresh` (`{refreshToken}`), tous deux `permitAll`. Réponse 200 `{accessToken, refreshToken, tokenType, expiresIn, user{id, fullName, roles}}` dans l'enveloppe `data`/`meta`, avec `Cache-Control: no-store` + `Pragma: no-cache`. |
| JWT (B-06) | RS256, `kid`, claims `sub`, `sid`, `authz_version`, `iss`, `aud`, `iat`, `exp`, `jti` ; validateurs d'issuer/audience/horloge (`clock-skew` 30 s). Clés lues en PEM inline ou fichier monté (`JWT_PRIVATE_KEY`/`JWT_PUBLIC_KEY`), paire éphémère en dev/test, **refus de démarrage en profil `prod` sans clés**. |
| Filtre d'authentification | `JwtAuthenticationFilter` avant `UsernamePasswordAuthenticationFilter` : décode, valide et pose un `AuthenticatedUser` (userId, sessionId, authzVersion) ; jeton absent ou invalide ⇒ requête non authentifiée, sans exception propagée. |
| Refresh opaque rotatif (N-05) | Jeton de 256 bits base64url, stocké en empreinte **SHA-256 hexadécimale** (V7, `token_hash` unique) ; rotation atomique avec verrou pessimiste (`SELECT … FOR UPDATE`) ; `family_id = session.getId()`. |
| Détection de réutilisation | Un refresh déjà consommé ⇒ révocation de **toute la famille + la session**, audit `AUTH_REFRESH_REUSE_DETECTED`, réponse 401 neutre. |
| Réponses neutres | Tous les échecs de login ⇒ `401 INVALID_CREDENTIALS` « Identifiants invalides. » ; tout échec de refresh ⇒ `401 INVALID_REFRESH_TOKEN`. Le motif précis (`UNKNOWN_USER`, `INVALID_PASSWORD`, `ACCOUNT_DISABLED`, `ACCOUNT_LOCKED`, `TOKEN_EXPIRED`…) n'existe que dans `audit_events` et `login_attempts`. Comparaison de temps constante sur email inconnu (hash factice exécuté). |
| Verrouillage (A-11) | `failed_login_attempts` incrémenté, verrouillage `locked_until` à 5 échecs (configurable) pour 15 min ; expiration du verrou = fenêtre d'essais remise à zéro ; login réussi remet le compteur à 0 et met à jour `last_login_at`. |
| Rate limiting (A-10, ADR-0009) | Fenêtre glissante en mémoire, clé `sha256(identifiant) | IP` : login 10/5 min, refresh 30/5 min. Contrôle **avant** toute lecture/écriture de base ⇒ `429 TOO_MANY_REQUESTS` sans écriture audit (journal WARN à la place). |
| Audit | `AUTH_LOGIN_SUCCESS`, `AUTH_LOGIN_FAILED`, `AUTH_REFRESH_ROTATED`, `AUTH_REFRESH_REJECTED`, `AUTH_REFRESH_REUSE_DETECTED` ; `AuditService.record` en propagation `MANDATORY` : l'écriture d'audit est **atomique** avec l'état. Les échecs sont retournés comme résultat (et non levés) afin que la transaction engagée soit bien committée avant la réponse 401/429. Aucun secret (mot de passe, jeton, empreinte) dans l'audit ni dans les logs. |
| Sessions / jetons | `auth_sessions` ouverte au login (`device_id`, IP, user-agent, `expires_at` glissant 30 j) ; `refresh_tokens` enchaînés par `replaced_by_id`. `deviceInfo.label` accepté mais **non persisté** (réservé à E9 — *à confirmer*). |
| Configuration | `app.security.jwt.*` et `app.auth.*` dans `application.yml`, tous surchargables par variables d'environnement ; `.env.example` enrichi sans secret. |
| Hors lot E3 | `logout`, `forgot/reset/change-password`, `GET /auth/me`, révocation manuelle de session ⇒ **E4**. RBAC effectif sur endpoints protégés ⇒ **E5** (les tests E3 interrogent `JwtAuthenticationFilter.authenticate` faute d'endpoint protégé). |

**Preuves d'exécution (2026-12-01) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **80 tests**, 0 échec, 0 erreur. |
| Tests E3 (37) | `JwtKeyLoaderTest` (6), `JwtAuthenticationFilterTest` (7), `InMemoryRateLimiterTest` (6), `TokenHasherTest` (5), `AuthLoginIntegrationTest` (7), `AuthRefreshIntegrationTest` (6). |
| Login réussi | 200, `accessToken`/`refreshToken` non vides, `tokenType=Bearer`, `expiresIn=900`, `user.roles[0]=AGENT`, `Cache-Control: no-store`, `meta.requestId` ; session et jeton persistés, `failed_login_attempts=0`, `last_login_at` renseigné, audit `AUTH_LOGIN_SUCCESS`. |
| Échecs neutralisés | Mauvais mot de passe, email inconnu et compte désactivé ⇒ même `401 INVALID_CREDENTIALS` ; motif distinct uniquement en audit/`login_attempts` ; aucune fuite du mot de passe tenté dans l'audit. |
| Verrouillage | 3 échecs (`app.auth.max-failed-attempts=3`) ⇒ `locked_until` positionné ; le bon mot de passe reste refusé pendant le verrou. |
| Rotation | 1 jeton consommé → `replaced_by_id` renseigné, ancien jeton refusé ensuite ; réutilisation ⇒ famille entière révoquée + session révoquée + audit `AUTH_REFRESH_REUSE_DETECTED`. |
| Rejets refresh | Jeton inconnu, expiré (contrainte V7 `expires_at > created_at` respectée dans le test), session révoquée ⇒ `401 INVALID_REFRESH_TOKEN` avec détail neutre. |
| Rate limit | Login : 10 × 401 puis `429 TOO_MANY_REQUESTS` ; refresh : 1 × 200, 29 × 401 puis `429`. |
| Clés JWT | PEM inline, fichiers montés, refus en l'absence de clé, refus d'une paire incomplète, message d'erreur sans contenu de clé. |

**Points à confirmer en revue (À VALIDER) :**

- `deviceInfo.label` accepté par le contrat mais non stocké : confirmer le report en E9 (gestion des appareils).
- Les 429 ne sont journalisés que en WARN (pas d'écriture base) : confirmer si un archivage des 429 est requis.
- Empreinte SHA-256 (et non Argon2) pour le refresh token : justification dans `TokenHasher` et ADR-0004, à contre-signature sécurité.

---

### 3.6 E4 — Sessions et cycle de vie du mot de passe (logout, récupération, changement, profil)

Contrat appliqué d'après `Catalogue_API.pdf` p. 5 (A-03 à A-07) et cadrage §5.4 (N-01, N-02, N-03) : aucun champ ni endpoint inventé.

| Élément | Contenu |
|---|---|
| Endpoints | `POST /api/v1/auth/logout`, `POST /api/v1/auth/forgot-password`, `POST /api/v1/auth/reset-password`, `POST /api/v1/auth/change-password`, `GET /api/v1/auth/me` — `permitAll` sur `forgot`/`reset`, authentification requise ailleurs. `PATCH /auth/me` (profil) : **reporté E6**. |
| Logout (A-03) | Révoque la session portée par l'access token et tous ses refresh tokens ; **idempotent** (second appel = 200, audit `ALREADY_REVOKED`), 200 `data` absent, `Cache-Control: no-store`. |
| Récupération (A-04) | `forgot-password` : réponse **neutre et identique** pour compte connu/inconnu ; jeton 32 octets aléatoires **haché SHA-256 en base**, usage unique, expiration 30 min (N-02, V8 `CHECK expires_at > created_at`). Nouvelle demande ⇒ jetons non utilisés précédents marqués utilisés (*hypothèse*, cf. ADR-0010). Rate limit `sha256(email) | IP` 5/15 min. |
| Livraison du jeton | Port `PasswordResetMailer` + `SmtpPasswordResetMailer` (`app.mail.*` env). **Sans canal : 503 `SERVICE_UNAVAILABLE` avant toute lecture de base** (aucun jeton, aucune écriture audit, réponse identique connu/inconnu). Échec d'envoi ⇒ 200 neutre conservé + audit `MAIL_SEND_FAILED` en échec. Jamais de jeton ni de destinataire en log. |
| Réinitialisation (A-05) | Jeton validé (inconnu/expiré/déjà utilisé ⇒ `401 INVALID_RESET_TOKEN`, audit `TOKEN_*`), politique appliquée **avant** consommation du jeton (400 ne consomme pas le jeton), mot de passe remplacé, **toutes** les sessions + refresh tokens révoqués (N-03), `must_change_password` remis à 0, compteur d'échecs remis à 0. Rate limit `sha256(token) | IP` 5/15 min. |
| Changement (A-06, N-03) | Ancien mot de passe exigé (échec ⇒ `401 INVALID_CREDENTIALS` audité `INVALID_PASSWORD`, rien n'est modifié). **Toutes les autres sessions révoquées, session courante conservée** (son refresh reste valide). `password_changed_at` mis à jour, `must_change_password` levé (B-04). |
| Politique N-01 (ADR-0010) | `PasswordPolicy` : **12 caractères min**, 200 max, **aucune règle de composition**, déni-liste embarquée `classpath:security/password-denylist.txt` (comparaison insensible à la casse, troncature 128). Violations ⇒ 400 `VALIDATION_ERROR` (`PASSWORD_TOO_SHORT`/`PASSWORD_TOO_LONG`/`PASSWORD_COMPROMISED`), mot de passe absent du message. |
| Profil (A-07) | `GET /auth/me` : `id, email, firstName, lastName, phone, active, mustChangePassword, lastLoginAt, passwordChangedAt, roles[{code,name,organizationId,projectId}], permissions` — **aucun secret** (hash, jeton, hash de jeton). Filtrage contextuel des permissions ⇒ E5. |
| Audit | `AUTH_LOGOUT`, `AUTH_PASSWORD_RESET_REQUESTED` (motif `UNKNOWN_USER` si compte absent), `AUTH_PASSWORD_RESET_SUCCESS/FAILED` (`TOKEN_USED`, `TOKEN_EXPIRED`…), `AUTH_PASSWORD_CHANGED/CHANGE_FAILED` — propagation `MANDATORY`, aucun secret, `PasswordService` **retourne un résultat** (pas d'exception) pour que la transaction d'audit soit committée avant la réponse 401/429/503. |
| OpenAPI (N-09, ADR-0011) | `@Tag` + `@Operation` (résumé, description) + `@ApiResponses` (codes) sur les 7 endpoints auth ; sécurité posée **opération par opération** par `OpenApiCustomizer` : `bearerAuth` sur les protégés, `"security": []` explicite sur les publics, liste blanche par `operationId` (un nouvel endpoint est sécurisé dans la doc par défaut). |
| Hors lot E4 | `PATCH /auth/me` ⇒ **E6** ; `GET /auth/sessions`, `DELETE /auth/sessions/{id}`, `POST /auth/sessions/revoke-others` (A-12) ⇒ **E9 (P1)** ; vérification en ligne HIBP ⇒ **E8** ; RBAC effectif ⇒ **E5**. |

**Preuves d'exécution (2026-12-01) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **108 tests**, 0 échec, 0 erreur, jar empaqueté. |
| Tests E4 (28) | `PasswordPolicyTest` (5), `AuthLogoutIntegrationTest` (4), `PasswordChangeIntegrationTest` (4), `PasswordResetIntegrationTest` (6), `ForgotPasswordMailDisabledIntegrationTest` (2), `MeIntegrationTest` (3), `AuthOpenApiDocumentationIntegrationTest` (4). |
| Logout | 200 + `no-store`, session et refresh révoqués en base, ancien refresh refusé ensuite, idempotence (2ᵉ appel 200, audit `ALREADY_REVOKED`), sans jeton ⇒ 401 `UNAUTHENTICATED`. |
| Changement | Deux sessions ouvertes ⇒ après changement 1 révoquée / 1 vivante, refresh courant OK, ancien mot de passe refusé, nouveau accepté, `must_change_password` levé ; mauvais ancien mot de passe ⇒ 401 audité sans modification du hash ; mot de passe court ⇒ 400 `PASSWORD_TOO_SHORT` sans consommer la session. |
| Récupération | Jeton en base = `sha256(jeton livré)`, usage unique, expiration (V8 respectée), toutes les sessions révoquées après reset, weak password avant consommation, 429 au 6ᵉ appel `forgot`. |
| Sans SMTP | `known`/`inconnu` ⇒ corps strictement identiques 503 `SERVICE_UNAVAILABLE`, **0 jeton créé**, **0 écriture audit**. |
| Profil | 200 avec rôles `AGENT` + 6 permissions + `organizationId`, `projectId` absent, aucun champ secret (`password*`, `*Token*`), sans jeton ⇒ 401. |
| OpenAPI N-09 | 7 résumés présents, codes 400/401/429/503 documentés, publics en `"security": []`, protégés en `bearerAuth`, `components.securitySchemes.bearerAuth`. |

**Points à confirmer en revue (À VALIDER) :**

- **Déni-liste locale** (`security/password-denylist.txt`) vs vérification en ligne HIBP : couverture acceptable pour le Module 0 ? Report d'une éventuelle vérification en ligne à **E8** (décision actée).
- **Invalidation des jetons de reset précédents** à chaque nouvelle demande : hypothèse de sécurité, non prescrite explicitement par le catalogue.
- **SMTP** : canal absent par défaut (503) ; fournir un SMTP de dev/staging pour la recette (cf. §9).
- `PATCH /auth/me` et A-12 (liste/révocation des sessions) restent hors lot E4 : **E6** et **E9** respectivement.

---

### 3.7 E5 — RBAC effectif, périmètres et anti-IDOR

Contrat appliqué d'après NFR-SEC-02 (RBAC + périmètre à chaque requête, refus par défaut), cadrage §8 ligne E5 (`PermissionEvaluator`, `ScopeGuard`, method security, cache `authz_version`, anti-IDOR), §2.3 (U-09, U-10), §5.2, §5.4 (N-06) et ADR-0003/ADR-0012. Aucun endpoint métier inventé : la chaîne est éprouvée par une **sonde de test** (sources de test uniquement) ; les endpoints d'E6 réutiliseront exactement les mêmes mécanismes.

| Élément | Contenu |
|---|---|
| Ports (`common.security`) | `PermissionEvaluator` (`snapshotOf`, `hasPermission` par défaut, `invalidate`), `ScopeGuard` (`requireOrganization/Project/Zone`), `AuthorizationSnapshot` (`authzVersion` + permissions), `ZoneScope` (exactement un niveau géographique, B-02). |
| Implémentations (`identity.application`) | `UserAuthorizationService` : instantané `authz_version` + union des permissions des affectations, cache mémoire TTL `app.auth.authz-cache-ttl` (30 s par défaut, borné 10 000 entrées, cache négatif des comptes inconnus) ; `PerimeterScopeGuard` : lecture seule, 404 « Ressource introuvable. » pour cible hors périmètre **ou inexistante**. |
| Filtre JWT | Pose les codes de permission comme `GrantedAuthority` ; **refus par défaut** à trois niveaux : compte inconnu/inactif ou `authz_version` périmé ⇒ **401** (récupération par refresh), permission absente ⇒ **403**, périmètre non couvert ⇒ **404** (B-12, anti-énumération). |
| Couverture des périmètres (*À VALIDER*) | **Organisation** : l'affectation nomme l'organisation cible. **Projet** : affectation bornée ⇒ ce projet ; affectation organisation large ⇒ tous les projets de l'organisation. **Zone** : couverture hiérarchique le long `regions → departments → communes → villages` (région ⇒ tout le dessous, commune ⇒ ses villages, niveau égal ⇒ égalité stricte). |
| Anti-IDOR | `requireOrganization`/`requireProject`/`requireZone` appelés côté serveur sur la ressource ciblée : hors périmètre et inconnu renvoient un corps RFC 9457 **identique** (`detail`, `title` — `requestId` diffère), testé par comparaison de réponses. |
| Method security | `@EnableMethodSecurity` déjà actif (E1) ; `@PreAuthorize("hasAuthority('<permission>')")` est le moyen de protéger les endpoints — exercé sur la sonde de test. |
| Sonde de test | `AuthorizationProbeController` (`src/test`) : `GET /api/v1/_probe/permission` (`audit:read` — 401/403/200) et `GET /api/v1/_probe/organization/{id}` (`ScopeGuard` — 200/404 identique). Enregistrée par `@TestConfiguration` imbriqué : **jamais empaquetée dans le jar livré**, jamais dans l'OpenAPI de production. |
| Configuration | `app.auth.authz-cache-ttl` (`AUTH_AUTHZ_CACHE_TTL`, défaut `PT30S`) dans `application.yml` + `.env.example`. |
| ADR | **ADR-0012** (Accepté) : ports/implémentations, permissions en autorités, cache versionné, règles de périmètre, 401-stale, alternative « permissions dans le JWT » écartée. |
| Hors lot E5 | Endpoints de lecture des référentiels géographiques (§6) : **non livrés** dans ce lot centré autorisation — **À ARBITRER** (E6 ou lot dédié) ; écriture/import des référentiels : X-02, **HORS LOT/P1**. |

**Preuves d'exécution (2026-12-01) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **129 tests**, 0 échec, 0 erreur, jar empaqueté. |
| `AuthorizationEnforcementIntegrationTest` (10) | sans jeton ⇒ 401 `UNAUTHENTICATED` ; sans droit ⇒ 403 `ACCESS_DENIED` ; avec droit ⇒ 200 ; sans affectation ⇒ 403 (refus par défaut) ; compte inconnu ⇒ 401 ; compte désactivé ⇒ 401 ; `authz_version` périmé ⇒ 401 puis récupération par refresh ⇒ 200 ; cache servi jusqu'à `invalidate()` puis 401 ; organisation hors périmètre vs inconnue ⇒ 404 au corps identique (detail/title égaux, requestId différents) ; sans affectation ⇒ 404. |
| `PerimeterScopeGuardIntegrationTest` (3) | organisation : propre 200, tierce 404, sans affectation 404, inconnu 404 identique ; projet : affectation bornée vs organisation large vs projet d'une autre organisation vs inconnu ; zone : hiérarchie complète (région/département/commune/village, couverture descendant, refus latéral et au-dessus, inconnu). |
| `JwtAuthenticationFilterTest` (10) | +3 E5 : permissions de l'instantané = autorités, version périmée refusée, compte inconnu refusé (les 7 tests E3 adaptés au nouveau constructeur). |
| `RbacSeedInvariantsTest` (3) | catalogue borné aux 10 ressources du socle (aucun droit métier/nominatif ⇒ ADMIN sans nominatif), ADMIN = exactement le catalogue, AGENT = exactement ses 6 permissions sans droit d'administration. |
| `ZoneScopeTest` (2) | usines à niveau unique, 0 ou plusieurs niveaux rejetés à la construction. |
| Revue diff | Aucun secret, aucun endpoint de production ajouté, sonde uniquement dans `src/test`. |

**Points à confirmer en revue (À VALIDER) :** *arbitrés par la validation utilisateur de E6 le 2026-12-01 — les règles ci-dessus font foi, réouverture seulement en cas de contestation métier.*

- **Couverture du projet** par une affectation organisation large (ADR-0003 laissait l'ambiguïté) : choisi « oui, tous les projets de l'organisation ».
- **Couverture de zone** : couverture hiérarchique descendant seulement (une affectation commune ne couvre pas son département) — hypothèse à confirmer avec le métier.
- **401 sur jeton à `authz_version` périmé** plutôt que 403 : récupération par refresh sans reconnexion — à confirmer côté client.
- **Contrat `invalidate()`** : toute écriture d'incrément `authz_version` (E6 : affectations, activations) doit l'appeler ; le TTL 30 s ne couvre que les écritures oublieuses.

---

### 3.8 E6 — Administration des utilisateurs, rôles, permissions et affectations

Contrat appliqué d'après le cadrage §2.3 (U-01 à U-13), §5.2, §5.4 (N-06) et ADR-0012 : les quinze endpoints d'administration réutilisent le périmètre, l'autorisation et le cache déjà éprouvés en E5 — aucun mécanisme nouveau inventé.

| Élément | Contenu |
|---|---|
| Endpoints livrés | `GET/POST /users`, `GET/PATCH /users/{userId}`, `POST /users/{userId}/activate`, `POST /users/{userId}/deactivate`, `POST /users/{userId}/unlock`, `POST /users/{userId}/roles`, `DELETE /users/{userId}/roles/{assignmentId}` ; `GET/POST /roles`, `GET/PATCH /roles/{roleId}`, `PUT /roles/{roleId}/permissions` ; `GET /permissions`. |
| Création (B-04) | `POST /users` : aucun mot de passe dans la requête — temporaire serveur (20 caractères, alphabet sans ambiguïtés, `SecureRandom`), retourné **une seule fois** en 201 (`temporaryPassword`), `must_change_password=true`, `created_by`=acteur, validation politique N-01 ; aucun secret dans l'audit/log. |
| Modification (B-08) | `PATCH /users/{userId}` : seuls `firstName`, `lastName`, `phone`, `email` acceptés (absent = inchangé, ≥1 champ requis) ; `active` en corps → 400 `VALIDATION_ERROR` champ `active` vers commandes dédiées ; inconnu → 400 ; `If-Match` optionnel → 409. |
| Cycle de vie | `activate`/`deactivate`/`unlock` : idempotents (200 toujours), audités, bump `authz_version` uniquement sur transition effective ; `deactivate` révoque sessions + refresh tokens (`ACCOUNT_DEACTIVATED`) puis invalide les droits. |
| Rôles (B-07) | Rôles système protégés (PATCH/PUT permissions → 409) ; code normalisé en majuscules, unicité → 409 ; `PUT /roles/{id}/permissions` remplace atomiquement (liste vide acceptée, inconnu → 400 `fieldErrors` champ `permissionCodes`). |
| Affectations (B-12) | `POST /users/{id}/roles` : périmètre (organisation/projet/zone) validé ; affectation organisation large sans zone acceptée (À VALIDER — voir §9) ; `DELETE /users/{id}/roles/{assignmentId}` : suppression physique de la ligne + audit. |
| Dernier admin (B-10) | Refus des opérations retirant le dernier droit `role:update_permissions` (désactivation, retrait d'affectation, remplacement de permissions) : 409 + audit FAILURE (`LAST_ROLE_ADMINISTRATOR`) ; autorisé avec un second porteur. |
| Catalogue (U-08) | `GET /permissions` : lecture seule, groupé par ressource, catalogue seedé, droit `permission:read`, non paginé. |
| OpenAPI (N-09) | 15 opérations documentées (résumé, paramètres `q/status/roleId/page/size/sort`, réponses 200/201/400/401/403/404/409, exemples), `bearerAuth` par défaut, aucune opération publique inventée. |

**Preuves d'exécution (2026-12-01) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **176 tests**, 0 échec, 0 erreur, jar empaqueté. |
| Tests E6 | `UserAdministrationIntegrationTest` (17), `RoleAssignmentIntegrationTest` (8), `RoleAdministrationIntegrationTest` (9), `LastRoleAdministratorInvariantTest` (6), `PermissionCatalogIntegrationTest` (2), `AdminOpenApiDocumentationIntegrationTest` (5). |

**Points à confirmer en revue (À VALIDER) :**

- L'invariant B-10 est compté **au niveau plateforme** (tous comptes actifs détenant le droit) ; préciser avec le métier si la règle est par organisation.
- Une affectation d'administrateur **organisationnel large ne couvre pas de zone** : limite connue, confirmée en E6 — §9.
- Jetons d'accès après révocation (logout) : valables ≤ TTL — **À VALIDER** côté client.

### 3.9 E7 — Audit : consultation, filtres, immuabilité, minimisation

Contrat appliqué d'après ADR-0007 (D-01 à D-05, N-04), NFR-AUD-01/RG-30, le cadrage §2.3 (E7) et N-09 : consultation en lecture seule du journal append-only livré en E2, sans ajout d'opération d'écriture.

| Élément | Contenu |
|---|---|
| Endpoints livrés | `GET /api/v1/audit` (page), `GET /api/v1/audit/{eventId}` (détail) — lecture seule. |
| Filtres | `actorId`, `action`, `entityType`, `outcome` (`SUCCESS`/`FAILURE`), plage `from`/`to` (ISO-8601, sur `occurredAt`). |
| Pagination / tri | `page` à partir de 0, `size` plafonné, `sort` liste blanche `occurredAt, action, entityType, outcome` ; défaut `occurredAt,desc`. Tri inconnu → 400 `VALIDATION_ERROR`. |
| Autorisation | `audit:read` requis (`@PreAuthorize`) ; 401 sans jeton, 403 sans droit. Aucun endpoint public. |
| Contrat d'erreurs | Événement inconnu → 404 `NOT_FOUND` (« Ressource introuvable. »). Paramètre invalide → 400 `VALIDATION_ERROR`. |
| Immuabilité | Aucune API d'écriture/modification/suppression ; append-only garanti par trigger V11 et `AuditService` (`MANDATORY`/`REQUIRES_NEW`). |
| Minimisation (D-05) | DTO `AuditEventView` expose les champs d'audit utiles ; `beforeData`/`afterData` restent les JSON minimisés écrits par les flux métier — aucun secret ni donnée personnelle superflue. |
| OpenAPI (N-09) | Opérations documentées (résumé, description, paramètres, codes 200/400/401/403/404, schémas, exemples) ; `bearerAuth` par défaut via `OpenApiCustomizer`. |

**Preuves d'exécution (2026-12-01) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **184 tests**, 0 échec, 0 erreur. |
| Tests E7 | `AuditIntegrationTest` (7), `AdminOpenApiDocumentationIntegrationTest` étendu (audit list/detail). |

**Points à confirmer en revue (À VALIDER) :**

- La consultation est gouvernée par le droit global `audit:read` (sans filtrage par périmètre organisationnel). Confirmer si un admin d'organisation doit être limité à son périmètre.
- Politique de rétention/archivage des événements d'audit : hors E7 (opérationnel).

---

### 3.10 M0-AUDIT — Audit transversal et corrections (2026-12-05)

Audit de conformité du backend complet (M0-M11 + annexes) aux sources obligatoires (README, ARCHITECTURE, SUIVI, cadrages M0-M11, A3_A5_DECISIONS_A_VALIDER, recette, ADR, PDF) et au code réel (142 permissions référencées, contrôleurs, migrations V1-V48, tests, OpenAPI).

#### Anomalies identifiées

| ID | Anomalie | Décision |
|---|---|---|
| M0-A1 | Permissions `project:manage` et `user:manage` référencées par `@PreAuthorize` mais **absentes du seed** : les endpoints partage projet (A1.2) et effacement (A1.7) renvoyaient 403 systématiquement. | **Corrigé** (V49) — arbitrage utilisateur 2026-12-05 : `project:manage` → ADMIN/DIR/COORD/CP, `user:manage` → ADMIN seul. |
| M0-A2 | Même cause que A1 sur l'ensemble des endpoints A1.2/A1.7 (aucun test ne couvrait ces flux). | **Corrigé** (V49 + 7 tests). |
| M0-A3 | Endpoints `delegations` (A2.6) et `budget-lines` (A2.10) livrés « compile OK » **sans test d'intégration** (MVP annexes). | **Écart restant** — à traiter au lot d'audit du module correspondant (M2/M11). |
| M0-A4 | Export `docs/openapi/openapi.json` obsolète (31 paths) vs ~252 paths réellement exposés. | **Corrigé** — régénéré depuis `/v3/api-docs` (252 paths, 387 schémas). |
| M0-A5 | Tableaux de statuts `README.md` (arrêté à M4) et `ARCHITECTURE.md` (« couvre le Module 0 ») obsolètes. | **Corrigé** — README (M0-M11, arborescence 17 packages, V1..V49) et ARCHITECTURE (M0 + M1-M11). |
| M0-A6 | 6 permissions « orphelines » seedées (V12/V13) qu'aucun endpoint n'utilise : `settings:read`, `settings:update` (doublons de `setting:*` V37), `project:read_metadata`, `notification:read_own`, `session:read_own`, `session:revoke_own`, `mfa:manage_own` (endpoints MFA/sessions en `isAuthenticated()`). Inertes : aucun accès ouvert, aucun risque sécurité. | **Décision utilisateur 2026-12-05 : conserver + documenter.** Aucune migration de suppression. |

#### Corrections livrées

| Élément | Fichier |
|---|---|
| Migration seed permissions | `src/main/resources/db/migration/V49__seed_share_and_erasure_permissions.sql` (`project:manage` ADMIN/DIR/COORD/CP ; `user:manage` ADMIN ; idempotent `WHERE NOT EXISTS`) |
| Tests partage projet (A1.2) | `src/test/java/com/ong/se/project/ProjectShareIntegrationTest.java` (4 tests) |
| Tests effacement (A1.7) | `src/test/java/com/ong/se/beneficiary/ErasureIntegrationTest.java` (3 tests) |
| Compteur de migrations | `FlywayMigrationIntegrationTest` et `SeBackendApplicationTests` : 48 → **49** |
| Export OpenAPI | `docs/openapi/openapi.json` régénéré (252 paths, dont `/projects/{id}/shares*` et `/privacy/erasure-requests*`) |
| Documentation | `README.md` (statuts M0-M11, arborescence, migrations V49), `ARCHITECTURE.md` (périmètre M0+M1-M11) |

**Endpoints couverts par les nouveaux tests :** `GET/POST /api/v1/projects/{projectId}/shares`, `DELETE /api/v1/projects/{projectId}/shares/{shareId}` (`project:manage`) ; `GET/POST /api/v1/privacy/erasure-requests`, `POST .../{id}/approve`, `POST .../{id}/execute` (`user:manage`).

**Preuves d'exécution (2026-12-05) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **250 tests**, 0 échec, 0 erreur (baseline 243 + 7 nouveaux). |
| `ProjectShareIntegrationTest` | 4/4 PASS (201/200/409/204, 403 sans permission, 401 sans jeton, 404 hors périmètre, 404 inconnu). |
| `ErasureIntegrationTest` | 3/3 PASS (flux PENDING→APPROVED→EXECUTED + anonymisation vérifiée, 403/401, 404 inconnu). |
| Démarrage réel (jar, base locale) | Flyway : `Successfully applied 1 migration … now at version v49` ; `/actuator/health` 200 ; `/v3/api-docs` 200 → export régénéré. |

#### Écarts restants après M0-AUDIT

- **M0-A3** : tests d'intégration `delegations` et `budget-lines` non écrits (à faire avec l'audit du module porteur).
- **M0-A6** : permissions orphelines conservées (décision 2026-12-05), à revoir si un endpoint les adopte un jour.
- **Décisions A5** (`docs/cadrage/A3_A5_DECISIONS_A_VALIDER.md`) toujours ouvertes et non implémentées comme règles : partage bailleurs, privacy/effacement, workflow rapports, delegations, MFA, budget, visibilité transversale.

**Statut final du lot : `TESTÉ`** — corrections implémentées, tests exécutés, migration vérifiée (49), documentation et OpenAPI actualisés.

---

### 3.11 M1-AUDIT — Audit du module M1 Projets et programmes (2026-12-05)

Audit de M1 contre `docs/cadrage/M1_PROJETS_PROGRAMMES_CADRAGE.md`, ADR-0015, `docs/recette/M1_RECETTE_INVENTAIRE.md` et le code réel : 56 endpoints du package `project` (+ 3 sous `/projects` dans d'autres modules), tous couverts par un `@PreAuthorize` handler-par-handler, toutes les permissions `project:*`/`budget:*` référencées seedées (V17/V46/V49). **Aucun endpoint sans droit, aucune permission fantôme.**

#### Anomalies identifiées

| ID | Anomalie | Décision |
|---|---|---|
| M1-A1 | **Sécurité (IDOR) : `PartnerService` sans aucun `ScopeGuard`** sur les 4 endpoints projet (`GET/PUT/POST/DELETE /projects/{projectId}/partners[...]`) : un utilisateur d'une autre organisation avec `project:read`/`project:update` obtenait 200/204 au lieu de 404 (lecture **et écriture** sur le projet étranger). Constat : `ProjectService`, `BudgetService`, `ProjectShareService` appliquent tous `scopeGuard.requireProject`. | **Corrigé** — `requireProject` ajouté dans les 4 méthodes + `AuthenticatedUser` passé depuis le contrôleur. |
| M1-A2 | **Couverture nulle** : `PartnerController` (8 endpoints) et `BudgetController` (3 endpoints) livrés « compile OK » sans aucun test d'intégration (origine de l'écart M0-A3 pour budget). | **Corrigé** — `PartnerIntegrationTest` (4) + `BudgetIntegrationTest` (4). |
| M1-A3 | Permission `project:read_metadata` (V12) sans endpoint. | Déjà arbitré en **M0-A6** (conserver + documenter). |
| M1-A4 | Aucune permission `partner:*`/`activity:*` : les endpoints réutilisent `project:read/update/manage_structure/manage_team` (cohérent avec le cadrage §7 qui ne prévoit que le préfixe `project:*`). | **Comportement implémenté**, pas une anomalie — documenté. |
| M1-A5 | Table `partners` globale sans `organization_id` (V38) : le CRUD `/partners` est un référentiel global (compatible B-01 mono-tenant par défaut) ; en multi-organisation, les partenaires seraient visibles par toutes les orgs. | **Point ouvert — décision métier requise** (M1-V02 / A5 « partage bailleurs »). Non modifié : changer le modèle exige une migration + arbitrage. |
| M1-A6 | `ProjectStructureIntegrationTest` : 24+ appels HTTP dans une seule méthode `@Test` (régression non segmentée). | **Proposition d'amélioration** non prioritaire — à segmenter si le module est repris. |

#### Corrections livrées

| Élément | Fichier |
|---|---|
| Périmètre partenaires projet | `src/main/java/com/ong/se/project/api/PartnerController.java` (passe `@AuthenticationPrincipal`), `src/main/java/com/ong/se/project/application/PartnerService.java` (`scopeGuard.requireProject` sur `listProjectPartners`, `replaceProjectPartners`, `addProjectPartner`, `removeProjectPartner`) |
| Tests partenaires | `src/test/java/com/ong/se/project/PartnerIntegrationTest.java` (4 tests) |
| Tests budget | `src/test/java/com/ong/se/project/BudgetIntegrationTest.java` (4 tests) |

**Couverture ajoutée :** lifecycle partenaires (création, lien projet, remplacement), lifecycle budget (création 201, liste, PATCH, doublon code 409), refus 403 sans `project:update`/`budget:*`, 401 sans jeton, **404 hors périmètre** (régression M1-A1 sur les 4 opérations partenaires + budget), 404 inconnu.

**Preuves d'exécution (2026-12-05) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **258 tests**, 0 échec, 0 erreur (250 + 8 nouveaux). |
| `BudgetIntegrationTest` | 4/4 PASS. |
| `PartnerIntegrationTest` | 4/4 PASS (après correction d' assertion : l'AGENT hors organisation obtenait légitimement 404 ; le 403 est désormais isolé dans la même organisation). |

#### Écarts restants après M1-AUDIT

- **M1-A5** : modèle `partners` multi-organisations à arbitrer (M1-V02, décision A5 ouverte).
- **M1-A6** : segmentation du test structure (proposition).
- Décisions cadrage restantes ouvertes : M1-V04 (contrôles de clôture), M1-V05 (contenu summary), M1-V06 (modèle historique), M1-V08/RG-31 (partage bailleur — partiellement couvert par A1.2 `project_shares`).

**Statut final du lot : `TESTÉ`** — anomalie de sécurité corrigée, couverture ajoutée, 258 tests verts, aucune migration requise (aucun changement de schéma).

---

### 3.12 M2-AUDIT — Audit du module M2 Cadre logique (2026-12-05)

Audit de M2 contre `docs/cadrage/M2_CADRE_LOGIQUE_CADRAGE.md`, ADR-0016, `docs/recette/M2_RECETTE_INVENTAIRE.md` et le code réel : **18 endpoints, 18/18 avec `@PreAuthorize`** (`logframe:read/create/update/validate/publish`, toutes seedées en V19 avec mapping rôles), **`LogframeService` applique `scopeGuard.requireProject` sur les 17 méthodes publiques** (via `requireProject`/`requireLogframe`). **Aucun endpoint sans droit, aucune permission fantôme en code, aucun service sans périmètre.**

#### Anomalies identifiées

| ID | Anomalie | Décision |
|---|---|---|
| M2-A1 | **Couverture incomplète** : 7 endpoints sur 18 sans aucun test (GET list, PATCH/DELETE résultat, lien indicateurs, GET hypothèses, lien risques, PATCH hypothèse) ; GET détail testé uniquement en 403 ; export `json` (200) jamais testé (seul le 400 pdf) ; aucun test de périmètre projet pour M2 (résidu déclaré en recette M3 « tests négatifs/périmètre à compléter »). | **Corrigé** — 3 méthodes ajoutées à `LogframeIntegrationTest` (3 → 6). |
| M2-A2 | **Documentation** : `logframe:manage` référencé dans le tableau indicatif du cadrage M0 §3.3 alors qu'aucune seed ni aucun code ne l'utilise (réel : les 5 permissions `logframe:*` de V19). | **Corrigé** — note d'alignement ajoutée sous le tableau (le tableau reste indicatif, aucune règle réécrite). |
| M2-A3 | **Recette obsolète** : `M2_RECETTE_INVENTAIRE.md` annonçait `2/2 PASS` (3 tests réels) et le résidu « tests négatifs/périmètre à compléter ». | **Corrigé** — 6/6 PASS détaillé, résidu levé. |

#### Corrections livrées

| Élément | Fichier |
|---|---|
| Tests M2 étendus | `src/test/java/com/ong/se/logframe/LogframeIntegrationTest.java` (+3 méthodes) |
| Recette M2 | `docs/recette/M2_RECETTE_INVENTAIRE.md` (6/6, résidu levé) |
| Cadrage M0 (note) | `docs/cadrage/MODULE_0_CADRAGE.md` §3.3 (alignement `logframe:manage` indicatif → réel V19) |

**Couverture ajoutée :** 403 sur create/validate/publish/export **dans la même organisation** (isole le droit du périmètre), **404 périmètre** (admin d'une autre organisation : list, create, détail, ajout résultat, export), 401 sans jeton, et nominativement les 7 endpoints non testés (list/détail en 200, PATCH/DELETE résultat, liens indicateurs/risques, GET/PATCH hypothèses, export `format=json` → 200).

**Preuves d'exécution (2026-12-05) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **261 tests**, 0 échec, 0 erreur (258 + 3 nouveaux). |
| `LogframeIntegrationTest` | 6/6 PASS (3 existants + 3 nouveaux). |

#### Écarts restants après M2-AUDIT

- M2-V04 : export PDF/XLSX réel non implémenté (stub 400 documenté, décision d'origine).
- OpenAPI N-09 détaillé sur M2 (résidu de recette antérieur).
- Liens indicateurs/risques sans FK dure (M2-V02/V03, choix assumé en attendant M3/M9).

**Statut final du lot : `TESTÉ`** — aucune anomalie de sécurité, couverture et documentation corrigées, 261 tests verts, aucune migration requise.

---

### 3.12bis M2-FINAL — Finalisation du module M2 Cadre logique et théorie du changement (2026-12-06)

Finalisation complète de M2 sans réécrire l’architecture existante. Migration additive **V54** `V54__finalize_m2_logframe_theory_workflow.sql` : théorie du changement sur `logframes`, workflow `DRAFT/SUBMITTED/VALIDATED/PUBLISHED`, résultats enrichis (responsable, période, statut, sources de vérification), hypothèses typées, liens objectifs M1 (`logframe_result_objectives`), historique append-only (`logframe_history`), permissions `logframe:submit` et extension `logframe:validate` (DIR/COORD).

**Livré :**

| Élément | Fichier / preuve |
|---|---|
| Migration V54 | `src/main/resources/db/migration/V54__finalize_m2_logframe_theory_workflow.sql` |
| Service métier | `LogframeService` : CRUD, résultats, liens/déliens, hypothèses, workflow, version par copie, historique, théorie du changement, diagramme, validations |
| API | Contrôleurs M2 enrichis : submit/validate/return/reject/publish/versions/history/theory-of-change, GET résultat, désassociations |
| DTO formulaires | `LogframeView`, `TheoryOfChangeView`, `LogframeHistoryView`, `ReturnLogframeRequest`, `LinkObjectivesRequest`, requests enrichis |
| Tests | `LogframeIntegrationTest` **10/10 PASS** (cycle complet, workflow, versions, historique, doublons, hiérarchie, dates, périmètre projet, RBAC) ; `mvnw -B verify` **319 tests verts** |
| Documentation | Cadrage M2, ADR-0016, recette M2 et SUIVI alignés ; OpenAPI régénéré (**277 paths, 409 schémas**) |

**Contrôles métier ajoutés :** 1 IMPACT unique, chaîne IMPACT → EFFET → PRODUIT, ≥1 PRODUIT par EFFET, ≥1 indicateur + sources de vérification par PRODUIT, ≥1 hypothèse/condition externe, code unique par version, dates cohérentes validées avant mutation, responsable limité à l’organisation, activités/objectifs limités au projet, immutabilité des versions publiées, séparation soumissionnaire/validateur.

**Correctif notable :** `updateResult` valide désormais toutes les entrées **avant** de muter l’entité gérée, afin qu’une `ValidationException` ne laisse pas un résultat partiellement modifié dans le contexte de persistance (sinon un flush ultérieur violait `ck_logframe_results_dates` et produisait un 500).

**Écarts assumés :** export PDF/XLSX réel non implémenté (`format=json` livré, stub 400 documenté) ; liens indicateurs M3 et risques M9 conservés en UUID sans FK dure (M2-V02/V03).

**Statut final du lot : `TERMINÉ`** — code compilé, tests M2 verts, documentation et OpenAPI à jour.

---

### 3.13 M3-AUDIT — Audit du module M3 Indicateurs, cibles et réalisations (2026-12-05)

Audit de M3 contre `docs/cadrage/M3_INDICATEURS_CIBLES_REALISATIONS_CADRAGE.md`, ADR-0017, `docs/recette/M3_RECETTE_INVENTAIRE.md` et le code réel : **19 endpoints, 19/19 avec `@PreAuthorize`** (`indicator:read/create/update/manage_targets/manage_disaggregations/create_realisation/validate_realisation/recalculate/export`, toutes seedées en V21 avec mapping rôles ADMIN/SE complets, CP/COORD/DIR lecture+manage_targets+export), **`IndicatorService` applique `scopeGuard.requireProject` sur toutes les opérations sur ressource** (via `requireIndicator`/`requireProject`). **Aucun endpoint sans droit, aucune permission fantôme en code.**

#### Anomalies identifiées

| ID | Anomalie | Décision |
|---|---|---|
| M3-A1 | **Périmètre projet absent des listes** : `GET /api/v1/indicators` (sans `projectId`) et `GET /api/v1/projects` filtraient uniquement par organisation ; un utilisateur à affectation limitée à un projet voyait les métadonnées des autres projets de l'organisation alors que les accès directs renvoient 404 (`ScopeGuard.requireProject`) — fuite de métadonnées inter-projets, même classe que M1-A1. | **Corrigé** — `IndicatorService.list` et `ProjectService.list` (correction transverse **M1-A7**) filtrent sur les projets accessibles (affectation projet vs organisation), alignés sur `DashboardService`/`ExecutionService` ; 2 tests de non-régression. |
| M3-A2 | **Couverture incomplète** : 7 endpoints sur 19 sans aucun test (GET désagrégations/réalisations/détail réalisation, POST recalculate, PATCH/DELETE cible, POST reject) ; aucun test 401, aucun test 404 périmètre, aucun test de périmètre projet (résidu déclaré « scope cross-project à ajouter »). | **Corrigé** — `IndicatorIntegrationTest` 2 → 6 tests. |
| M3-A3 | **Documentation** : `indicator:manage` et `target:manage` référencés dans le tableau indicatif du cadrage M0 §3.3 alors qu'aucune seed ni aucun code ne les utilise (réel : 9 permissions `indicator:*` en V21). | **Corrigé** — note d'alignement étendue sous le tableau (le tableau reste indicatif, aucune règle réécrite). |
| M3-A4 | **Recette obsolète** : `M3_RECETTE_INVENTAIRE.md` annonçait `1/1 PASS` (2 tests réels) et le résidu « scope cross-project à ajouter ». | **Corrigé** — 6/6 PASS détaillé, résidu levé. |

#### Corrections livrées

| Élément | Fichier |
|---|---|
| Filtrage périmètre projet des listes | `src/main/java/com/ong/se/indicator/application/IndicatorService.java`, `src/main/java/com/ong/se/project/application/ProjectService.java` |
| Tests M3 étendus | `src/test/java/com/ong/se/indicator/IndicatorIntegrationTest.java` (+4 méthodes) |
| Test M1 transverse | `src/test/java/com/ong/se/project/ProjectIntegrationTest.java` (+1 méthode) |
| Recette M3 | `docs/recette/M3_RECETTE_INVENTAIRE.md` (6/6, anomalies M3-A1..A4, résidus RG-12/import/partenaires) |
| Recette M1 | `docs/recette/M1_RECETTE_INVENTAIRE.md` (statut, vérifications, M1-A7) |
| Cadrage M0 (note) | `docs/cadrage/MODULE_0_CADRAGE.md` §3.3 (alignement `indicator:manage`/`target:manage` indicatif → réel V21) |

**Couverture ajoutée :** 403 isolés (même organisation, aucun rôle) sur **19 opérations** M3 + 401 sans jeton, **404 périmètre** (admin d'une autre organisation sur **19 opérations** + liste vide 200), **périmètre projet** (affectation limitée : liste filtrée sur le projet d'affectation, 404 sur les accès directs, accès au projet d'affectation préservé), et nominativement les 7 endpoints non testés (GET désagrégations/réalisations/détail, recalculate CALCULATED 80 %, PATCH cible, DELETE cible désactivée, reject 400 sans motif puis REJECTED).

**Points de conception documentés (non bloquants) :** RG-12 — direction `DECREASE` stockée mais taux toujours calculé en ratio simple (`calculationMethod` non appliqué), formule exacte à valider avant implémentation ; workflow réalisation sans garde-fou d'état (reject d'une réalisation VALIDATED accepté) ; `requireZone` jamais appelé en M3 (`zoneLabel` = étiquette libre, aucun RG M3 ne l'exige) ; `POST /imports/indicators` (M11) = stub sans écriture d'indicateur ; partages de projet M0 reflétés en détail mais pas dans la liste des indicateurs.

**Preuves d'exécution (2026-12-05) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **266 tests**, 0 échec, 0 erreur (261 + 5 nouveaux). |
| `IndicatorIntegrationTest` | 6/6 PASS (2 existants + 4 nouveaux). |
| `ProjectIntegrationTest` | 9/9 PASS (8 existants + 1 nouveau). |

#### Écarts restants après M3-AUDIT

- RG-12 : formule `DECREASE` paramétrée non implémentée — décision métier à ouvrir (non bloquante, cf. recette M3).
- M3-V01/V03 : versioning formule avancé et exports csv/xlsx/pdf non implémentés (choix d'origine V01/V03).
- OpenAPI N-09 détaillé sur M3 ; contrat inchangé en audit (aucun endpoint/schéma modifié) — régénération non requise.
- Stub `POST /imports/indicators` (M11) et liste des indicateurs sans les partages M0 (observations, inchangés).

**Statut final du lot : `TESTÉ`** — anomalie de périmètre corrigée (M3-A1 + transverse M1-A7), documentation alignée, 266 tests verts, aucune migration requise.

---

### 3.13bis M3-FINAL — Finalisation du module M3 Indicateurs, cibles et réalisations (2026-12-06)

Finalisation complète du cycle de vie d'un indicateur, de sa définition à la mesure et à l'analyse. Migration additive **V55** `V55__finalize_m3_indicators_targets_realisations.sql` (V20/V21 conservées, données existantes reprises : `active=false` → `INACTIVE`).

**Modèle et API.** Indicateur enrichi (`indicator_type`, `means_of_verification`, `manager_id`, `status` `ACTIVE/INACTIVE/ARCHIVED`, `baseline_date`, `calculation_version`) ; cibles désagrégées (`disaggregation_id`, `disaggregation_value`) conservées par période ; réalisations enrichies (`justification`, désagrégation, dates de workflow) ; table `indicator_history` append-only. **25 endpoints M3** : catalogue filtré (`type`, `status`, `managerId`), fiche, CRUD, cibles (create/update/deactivate), désagrégations (create/update/delete protégé), réalisations (saisie, liste filtrée, détail, correction `PATCH`), validation/rejet, performance/recalcul avec désagrégation, statistiques par indicateur et agrégat multi-indicateurs, historique, résultats M2 liés, export JSON.

**Workflow et calculs.** `SUBMITTED → VALIDATED/REJECTED` uniquement, séparation des tâches RG-21 (déclarant ≠ validateur), correction hors `VALIDATED` remettant en `SUBMITTED`, `VALIDATED` immuable (409). Taux d'atteinte directionnel (`INCREASE = réalisé/cible×100`, `DECREASE = cible/réalisé×100`), cible nulle/absente → `N/A`, progression depuis la baseline, agrégations `SUM/AVERAGE/LAST/COUNT/MIN/MAX_VALIDATED`, refus des agrégats hétérogènes (projet, unité, sens, méthode), suppression de désagrégation utilisée refusée (409). Permissions `indicator:validate_realisation` étendues à `CP`/`COORD`/`DIR` (V55).

**Preuves d'exécution (2026-12-06) :**

| Vérification | Résultat |
|---|---|
| `mvnw -B verify` | `BUILD SUCCESS`, **328 tests**, 0 échec, 0 erreur. |
| `IndicatorIntegrationTest` | **15/15 PASS** (cycle de vie, `DECREASE`, zéro/N/A, valeurs nulles, cibles multiples, chevauchements, rejet/correction, immutabilité, désagrégations, statistiques, agrégats, RBAC/scope). |
| `FlywayMigrationIntegrationTest` / `SeBackendApplicationTests` | **3/3** et **3/3 PASS** (V55). |
| OpenAPI | Régénéré depuis `/v3/api-docs` : **281 paths, 418 schémas**. |

**Écarts assumés :** export CSV/XLSX/PDF = 400 explicite (`format=json` livré, M3-V03) ; stub `POST /imports/indicators` (M11) ; `zoneLabel` libre sans `ScopeGuard.requireZone` ; liste des indicateurs sans les partages M0 (observation non bloquante).

**Statut final du lot : `TERMINÉ`** — code compilé, 328 tests verts, migration V55 vérifiée, documentation et OpenAPI à jour.

---

### 3.14 M4-AUDIT — Audit du module M4 Formulaires, collecte, workflow et synchronisation offline (2026-12-05)

Audit de M4 contre `docs/cadrage/M4_FORMULAIRES_COLLECTE_SYNC_CADRAGE.md`, ADR-0018, `docs/recette/M4_RECETTE_INVENTAIRE.md` et le code réel : **32 endpoints, 32/32 avec `@PreAuthorize`** (15 form + 11 submission + 2 sync + 3 attachment + 1 import, droits seedés en V23 avec mapping ADMIN complet, SE formulaires+validate/reject, SUP lecture+validate_supervisor/reject, AGENT create/submit/correct+sync+upload), **`FormService`/`SubmissionService`/`SyncService` appliquent `scopeGuard.requireProject` sur les opérations sur ressource**. **Aucun endpoint sans droit, aucune permission fantôme en code** — mais **5 anomalies de périmètre/oracle en sécurité** et une couverture très incomplète.

#### Anomalies identifiées

| ID | Anomalie | Décision |
|---|---|---|
| M4-A1 | **Fuite multi-tenant des listes (critique)** : `FormService.list` et `SubmissionService.list` partaient de `cb.conjunction()` **sans aucun filtre** — `GET /forms` et `GET /submissions` sans `projectId` retournaient les données de **toutes les organisations** ; `GET /submissions?formId=<formulaire étranger>` exposait les soumissions d'un formulaire d'une autre organisation, alors que les accès directs renvoient 404 (`ScopeGuard`). | **Corrigé** — filtrage par projets accessibles (affectation organisation vs projet, pattern M3-A1/`DashboardService`) + 404 masqué sur `formId` hors périmètre. |
| M4-A2 | **Oracle à la création (IDOR)** : `SubmissionService.create` appelait `findByClientUuid` **avant** `requireProject` — un clientUuid existant dans une autre organisation rendait **409** révélant son existence (les 404 de périmètre venaient après). | **Corrigé** — ordre : formulaire → périmètre → doublon ; doublon étranger → **404 masqué**, doublon du même projet → 409 explicite. |
| M4-A3 | **Fuite `serverId` + empoisonnement sync** : `SyncService.processItem` traitait les branches DUPLICATE **avant** `requireProject` — un clientUuid étranger renvoyait `serverId`/`serverReceivedAt` de la soumission étrangère ; les receipts étaient écrits y compris pour un projet hors périmètre (contrainte unique `client_uuid` → empoisonnement possible). | **Corrigé** — périmètre d'abord (hors périmètre : REJECTED générique **sans écriture de receipt**), doublon même projet → DUPLICATE + `serverId`, doublon autre projet → CONFLICT **sans `serverId`** ; tous les receipts nouvellement écrits portent `project_id`. |
| M4-A4 | **IDOR `GET /sync/status`** : aucun contrôle de propriété sur `deviceId` alors que le cadrage prévoit « Agent propriétaire » (M4-V04) — n'importe quel utilisateur listait les receipts de n'importe quel device. | **Corrigé** — filtrage par périmètre projet : nouvelle colonne `sync_receipts.project_id` (**migration V50**, backfill depuis `submissions`), couverture recalculée via `ScopeGuard.requireProject` (affectations + parts) ; device hors périmètre → **liste vide** (identique à un device inconnu, anti-oracle) ; receipts historiques sans `project_id` ni soumission exclus (documenté). |
| M4-A5 | **IDOR attachments** : `PUT /attachments/{id}/chunks/{n}` et `POST /attachments/{id}/complete` acceptaient n'importe quel utilisateur sans vérifier le propriétaire alors que `upload-init` pose `createdBy`. | **Corrigé** — `createdBy == principal` exigé, sinon 404 masqué (`requireOwnedAttachment`), y compris pour un admin d'une autre organisation. |
| M4-A6 | **Couverture incomplète** : 17 endpoints sur 32 sans aucun test (GET/PATCH formulaire, questions PATCH/DELETE, versions, offline-package, listes/détail soumissions, draft, reject, request-correction, corrections, sync/status, attachments ×3, imports) ; aucun 401, aucun 403 isolé, aucun 404 périmètre/projet, règle créateur≠validateur non testée. | **Corrigé** — `CollectionIntegrationTest` 4 → **13 tests**. |
| M4-A7 | **Documentation** : `form:manage`, `submission:validate_n1`, `submission:validate_n2` référencés dans le tableau indicatif M0 §3.3 alors qu'aucune seed ne les utilise (réel : 16 permissions en V23 ; N1 = `submission:validate_supervisor`, N2 = `submission:validate`). | **Corrigé** — note d'alignement étendue sous le tableau. |
| M4-A8 | **Migration** : le filtrage de `sync/status` exige `sync_receipts.project_id` (impossible de déterminer le périmètre d'un receipt sans soumission). | **Corrigé** — **V50__add_project_id_to_sync_receipts.sql** (nouvelle migration, V22/V23 inchangées) ; `FlywayMigrationIntegrationTest` et `SeBackendApplicationTests` portés de V49 à V50. |

#### Corrections livrées

| Élément | Fichier |
|---|---|
| Périmètre des listes forms/soumissions + `formId` | `src/main/java/com/ong/se/collection/application/FormService.java`, `src/main/java/com/ong/se/collection/application/SubmissionService.java` |
| Oracle de création clientUuid | `src/main/java/com/ong/se/collection/application/SubmissionService.java` |
| Sync : périmètre d'abord + doublons sans `serverId` étranger | `src/main/java/com/ong/se/collection/application/SyncService.java` |
| Sync : filtrage `status` par périmètre | `src/main/java/com/ong/se/collection/application/SyncService.java`, `src/main/java/com/ong/se/collection/domain/SyncReceiptEntity.java` |
| Attachments : propriétaire exigé | `src/main/java/com/ong/se/collection/api/AttachmentController.java` |
| Migration périmètre receipts | `src/main/resources/db/migration/V50__add_project_id_to_sync_receipts.sql` (+ `FlywayMigrationIntegrationTest`, `SeBackendApplicationTests` V49→V50) |
| Tests M4 étendus | `src/test/java/com/ong/se/collection/CollectionIntegrationTest.java` (+9 méthodes, 4 → 13) |
| Recette M4 | `docs/recette/M4_RECETTE_INVENTAIRE.md` (13/13, anomalies M4-A1..A8, résidus) |
| Cadrage M0 (note) | `docs/cadrage/MODULE_0_CADRAGE.md` §3.3 (alignement `form:manage`/`submission:validate_n1/n2` indicatif → réel V23) |

**Couverture ajoutée :** 403 isolés (même organisation, aucun rôle) sur les **32 opérations** M4 + 401 sans jeton, **404 périmètre** (admin étranger sur formulaires/soumissions dont le nouveau filtre `formId`, listes vides 200, sync REJECTED sans serverId, attachments étrangers), **périmètre projet** (SE affecté : listes filtrées, 404 sur accès directs, accès au projet d'affectation préservé), **oracles/IDOR** (clientUuid étranger 404 masqué, `sync/status` filtré org+projet avec device étranger en liste vide, `sync/batch` sans fuite de `serverId`, attachments au propriétaire), **séparation des tâches** (créateur bloqué en 403 en validation finale) et nominativement les 17 endpoints non testés.

**Points de conception documentés (non bloquants) :** BF-M4-06 (validation serveur du payload non implémentée) ; `@Valid` absent sur reject/request-correction/corrections ; `SyncBatchRequest.items` sans `@Size` ; lat/lon sans bornes (risque 500) ; `REJETEE` terminal ; contrôle créateur≠validateur au N2 uniquement (N1 sans contrôle — à confirmer) ; `reactivate` ne nettoie pas `expiresAt` ; receipt `REJECTED` verrouille définitivement le `clientUuid` ; receipts historiques sans `project_id` exclus de `sync/status` ; items hors périmètre sans trace dans `sync/status` (anti-empoisonnement) ; oracle résiduel d'existence d'un `clientUuid` déjà connu (UUIDv4 non devinable) ; listes sans les partages M0 (observation commune à M3) ; stub `POST /imports/collections` (400, M11) ; `assignedToMe` absent ; ADR-0018 « Proposé ».

**Preuves d'exécution (2026-12-05) :**

| Vérification | Résultat |
|---|---|
| `mvnw verify` | `BUILD SUCCESS`, **275 tests**, 0 échec, 0 erreur, jar empaqueté (266 + 9 nouveaux). |
| `CollectionIntegrationTest` | 13/13 PASS (4 existants + 9 nouveaux). |
| `FlywayMigrationIntegrationTest` / `SeBackendApplicationTests` | 3/3 PASS chacune (V50 courante, 50 migrations appliquées). |

#### Écarts restants après M4-AUDIT

- Résidus M4-V01..V06 (schéma JSONB MVP, notifications, stockage objets chunked, purge offline, import Excel/CSV stub, PWA) — choix d'origine, cf. recette M4.
- BF-M4-06 (validation serveur du payload), workflows `REJETEE` terminal / N1 sans contrôle créateur≠validateur / `reactivate`+`expiresAt` — arbitrages métier à confirmer.
- Verrouillage du `clientUuid` par un receipt `REJECTED`, receipts historiques sans `project_id` exclus de `sync/status`, oracle résiduel sur `clientUuid` connu — documentés en recette.
- OpenAPI N-09 détaillé sur M4 ; contrat inchangé en audit (aucun endpoint/schéma modifié, la colonne V50 est interne) — régénération non requise.

**Statut final du lot : `TESTÉ`** — 5 anomalies de sécurité corrigées (M4-A1..A5), migration V50 créée, documentation alignée, 275 tests verts.

---

### 3.14bis M4-FINAL — Finalisation du module M4 Formulaires, collecte, synchronisation offline, pièces jointes et imports (2026-12-06)

Finalisation de M4 pour un usage terrain réel, y compris en connectivité limitée. Migration **V56** strictement additive (V22/V23/V36/V50 inchangées).

#### Livré

| Domaine | Contenu |
|---|---|
| Formulaires | Types normalisés (texte, nombre, date, booléen, choix, choix multiple, GPS, photo, fichier), options, obligatoires, conditions `showIf`/`visibleIf`, sections, ordre, validate/publish, versions immuables identifiables (`publishedVersionId`, `versionNumber`), archive/expire/reactivate/status, offline-package. |
| Collecte | Agent affecté, projet, zone, date de collecte, répondant/bénéficiaire, réponses, statut, justificatifs, soumission, validation N1/N2, rejet et correction motivés, historique. Rejet non terminal. |
| Validation serveur | `SubmissionValidator` : types, obligatoires, options, GPS borné, références fichier, cohérence formulaire/réponses ; rejoué à la création, à la soumission et à la synchronisation. |
| Synchronisation | `sync_devices` (un appareil → un propriétaire), refus global d'un appareil d'autrui, `sync_receipts.owner_id`, `GET /sync/status` propriétaire + périmètre, doublons/conflits sans fuite de `serverId`, rejets non persistés pour reprise. |
| Pièces jointes | Upload multipart direct ou fragments réellement stockés via `ObjectStorageService`/`LocalObjectStorageService` (M10), 1 Mo/fragment, max 20 Mo, validation extension/type, SHA-256 serveur, vérification hash/taille, assemblage, finalisation, download sécurisé, suppression, nettoyage `@Scheduled` des uploads abandonnés. |
| Imports | CSV/XLSX/XLS réels (Apache POI + commons-csv), colonnes obligatoires et alias, validation métier, erreurs par ligne, doublons, idempotence SHA-256 + formulaire + créateur, table `collection_import_jobs`, traitement partiel par ligne (`REQUIRES_NEW`). |
| RBAC | `attachment:read` accordé aux rôles opérationnels ; ADMIN reste strictement technique (V52). |

#### Corrections M4-FINAL

| ID | Anomalie | Décision |
|---|---|---|
| M4-F1 | Pièces jointes non réelles (pas d'octets, pas de hash, pas de download/nettoyage). | Stockage réel M10, fragments, SHA-256, type/taille, finalisation, download, nettoyage. |
| M4-F2 | Import simulé (400). | Import CSV/Excel réel, erreurs par ligne, idempotence, job dédié. |
| M4-F3 | `GET /sync/status` ne vérifiait pas l'appartenance de l'appareil à l'utilisateur authentifié. | `sync_devices` + `owner_id`, contrôle propriétaire, refus global, receipts rejouables. |
| M4-F4 | BF-M4-06 non implémenté (payload non contrôlé). | `SubmissionValidator` complet. |
| M4-F5 | Métadonnées de collecte absentes. | V56 + `applyCollectionMetadata` (agent/zone/date/répondant/bénéficiaire, bornes GPS). |
| M4-F6 | Conflits M11 (`import_jobs`, `GET /imports/{jobId}`). | `collection_import_jobs` + `GET /imports/collections/{jobId}`. |
| M4-F7 | Import 500 (`AuditService` MANDATORY sans transaction). | `@Transactional` + lignes `REQUIRES_NEW` + job FAILED en transaction séparée. |
| M4-F8 | V56 aurait re-accordé des droits métier à ADMIN. | `attachment:read` réservé aux rôles opérationnels. |
| M4-F9 | Tests d'identité dépendants d'un comptage global dans la base partagée. | Filtrage par acteur dans `AuditIntegrationTest`/`AuthLoginIntegrationTest`. |

#### Vérifications

- `mvnw.cmd -B verify` : **BUILD SUCCESS, 334 tests**, 0 échec, 0 erreur, jar empaqueté (2026-12-06).
- `CollectionIntegrationTest` : **19/19 PASS** (upload réel, mauvais type/taille/hash, doublon, sync répétée, conflit, mauvais propriétaire, autre organisation, version incompatible, imports CSV/XLSX, reprise).
- `FlywayMigrationIntegrationTest` 3/3 et `SeBackendApplicationTests` 3/3 (V56).
- OpenAPI régénéré depuis `/v3/api-docs` : **286 paths, 423 schémas** (nouveaux chemins M4 inclus).

#### Écarts restants

- Antivirus non intégré (validation type/taille/hash uniquement) ; PWA/IndexedDB et notifications hors backend M4.
- Import partiel par conception (lignes valides conservées, erreurs par ligne, pas d'atomicité globale).
- Contrôle créateur≠validateur à la validation finale N2 (règle du cadrage) ; N1 non contraint.

---

### 3.14ter M5-FINAL — Finalisation du module M5 Suivi de l'exécution et actions correctives (2026-12-06)

Finalisation de M5 pour un suivi opérationnel complet de l'exécution et un mécanisme traçable de correction des écarts. Migration **V57** strictement additive (V24/V25 inchangées).

#### Livré

| Domaine | Contenu |
|---|---|
| Suivi activités | Zone, dates réelles, justificatifs, blocage (`blocked`, `blocked_reason`), responsable, composante, quantités planifiée/validée, unité, taux, statut. Synthèse projet par activité et composante, timeline avec jalons. |
| Progression | Workflow `DRAFT → SUBMITTED → VALIDATED/REJECTED`, rejet motivé, version corrective, `submitted_at`/`decision_comment`. Calcul quantité validée / planifiée × 100, agrégation pondérée par `weight`. Passage automatique `ACHEVEE` et réouverture si correction sous 100 %. |
| Écarts/retards | `GET /activities/overdue` et variance : retards, écarts de réalisation, objectifs non atteints, activités bloquées, causes et actions correctives liées. |
| Actions correctives | Cause, responsable, échéance, priorité, avancement, preuves, vérification séparée, clôture/annulation dédiées, historique append-only typé. Liens activité/projet (FK) et risque/recommandation (références souples contrôlées). |
| Missions terrain | Zone, responsable, équipe, programme, constats, preuves, dates réelles, validation. Workflow `PLANNED → IN_PROGRESS → DONE → VALIDATED`, plus `CANCELLED`. |
| RBAC | `field_mission:read/create/update/validate`, `corrective_action:verify` (V57), jamais ADMIN. `@PreAuthorize` + `ScopeGuard` + audit sur chaque transition. |

#### Corrections M5-FINAL

| ID | Anomalie | Décision |
|---|---|---|
| M5-F1 | Activité sans zone, dates réelles, justificatifs ni blocage. | V57 + champs `ActivityView`/`CreateActivityRequest`/`UpdateActivityRequest` et `ProjectService`. |
| M5-F2 | Avancement validable directement depuis `DRAFT`, sans soumission ni motif de rejet. | Workflow `submit`/`validate`/`reject`, validation depuis `SUBMITTED` uniquement, rejet motivé. |
| M5-F3 | Taux d'exécution non agrégé et complétion incohérente. | Agrégation composante/projet pondérée, `ACHEVEE` automatique, contrôle de complétion M1 (quantité validée + jalons). |
| M5-F4 | Actions correctives sans cause, recommandation, avancement, vérification ni annulation. | V57 + workflow `OPEN/IN_PROGRESS/DONE/CANCELLED`, `verify`, `cancel`, historique typé. |
| M5-F5 | Missions terrain limitées (pas de zone/équipe/programme/constats/preuves/validation). | V57 + `FieldMissionService` complet, workflow et validation. |
| M5-F6 | Absence de permissions dédiées missions/vérification ; risque de ré-accorder des droits à ADMIN. | V57 : permissions opérationnelles uniquement, ADMIN exclu (V52). |

#### Vérifications

- `mvnw.cmd -B verify` : **BUILD SUCCESS, 340 tests**, 0 échec, 0 erreur, jar empaqueté (2026-12-06).
- `ExecutionIntegrationTest` : **16/16 PASS** (flux progress/action corrective, transitions, calculs, retards/blocages, vérification/annulation, filtres, missions, RBAC, périmètre, version corrective).
- `ProjectIntegrationTest` 13/13, `FlywayMigrationIntegrationTest` 3/3, `SeBackendApplicationTests` 3/3 (V57).
- OpenAPI régénéré depuis `/v3/api-docs` : **291 paths, 432 schémas**.

#### Écarts restants

- Pondération avancée par unité non implémentée ; pas de conversion d'unité.
- Références M9/M7/M10 souples (contrôle applicatif, pas de FK dure) ; contrôle d'existence documentaire non systématique.
- Export de rapport M5 et tableau de bord dédié hors périmètre (M11/M12).

---

### 3.14quater M6-FINAL — Finalisation du module M6 Tableaux de bord et analyses (2026-12-06)

Finalisation de M6 pour produire des statistiques réelles à partir de M1/M3/M5/M7/M8/M9, avec profils, filtres, séries, répartitions, périmètres stricts et exports. Migrations **V58/V59** strictement additives (V26/V27 inchangées).

#### Livré

| Domaine | Contenu |
|---|---|
| Vue globale / portefeuille | `overview` et `portfolio` : projets/statuts, activités, indicateurs, bénéficiaires, risques, actions correctives, évaluations, budget. Sections filtrées par permission de domaine pour éviter les fuites. |
| Indicateurs M3 | Réalisations validées / cibles recalculées par unité/direction/méthode, sans addition de taux. Répartition par niveau, cible et taux d'atteinte. |
| Exécution M5 | Statuts activités, achevées/en cours/retard/bloquées, quantités planifiées/validées, taux d'exécution, actions correctives ouvertes/en retard/critiques. |
| Bénéficiaires M8 | Bénéficiaires uniques, direct/indirect, ménages, interventions, répartition par sexe et tranche d'âge. |
| Risques M9 | Risques par statut/criticité, matrice probabilité × impact, mesures ouvertes et en retard. |
| Évaluations M7 | Évaluations par statut/type, recommandations ouvertes/en cours/mises en œuvre. |
| Géographie / zones | `geography` et `zones` par niveau région/département/commune/village : projets, activités, bénéficiaires, interventions, budget. |
| Périodes / séries | `periods`, `series` et `breakdown` avec granularité (`DAY/WEEK/MONTH/QUARTER/YEAR`) et dimensions (`PROJECT_STATUS`, `INDICATOR_LEVEL`, `ZONE`, `DONOR`, etc.). |
| Budget | Prévision (`projects.budget_amount`), engagement (`budget_lines.committed_amount`), dépense (`budget_lines.actual_amount`), disponible et taux, par devise. `NOT_AVAILABLE` ciblé sans lignes. |
| Profils / filtres | `me` expose profil et sections ; `filters` expose projets, bailleurs, zones, statuts et granularités du périmètre. |
| Périmètre / RBAC | Résolution projet > village > commune > département > région > organisation + partages actifs. Permissions V58 `dashboard:overview:read`, `dashboard:filter:read`, `dashboard:evaluation:read`, `dashboard:profile:read` ; V59 complète les profils (DIR exécution/géographie, COORD bénéficiaires/tendances, CP indicateurs/géographie, SE exécution, SUP exécution/géographie). Jamais ADMIN. |
| Exports | `POST /dashboards/export` avec `format`, `filters`, `section` ; CSV/JSON privé au créateur. |

#### Corrections M6-FINAL

| ID | Anomalie | Décision |
|---|---|---|
| M6-F1 | Domaines M7/M8/M9 renvoyaient `NOT_AVAILABLE` alors que les sources sont livrées. | Agrégats réels branchés sur évaluations, bénéficiaires/interventions et risques/mitigations. |
| M6-F2 | Budget limité au montant prévu, sans distinguer engagement/dépense. | Lecture `budget_lines` ; prévu/engagé/dépensé/disponible/taux ; `NOT_AVAILABLE` si aucune ligne. |
| M6-F3 | Vue globale sans gating : risque de fuite d'agrégats entre profils. | `overview`/`portfolio`/`project` n'agrègent que les domaines autorisés par permission. |
| M6-F4 | Pas de vues par zone/période/série/répartition ni de filtres disponibles. | Endpoints `zones`, `periods`, `series`, `breakdown`, `filters`, `me` et paramètres associés. |
| M6-F5 | Profils non exposés, permissions transverses manquantes. | V58 (4 permissions, mappings opérationnels, 13 index) + `DashboardProfileView`. |
| M6-F6 | Tests M6 mono-scénario, sans contrôle des calculs ni des périmètres. | `DashboardIntegrationTest` réécrit avec jeu de données M1/M3/M5/M7/M8/M9 et 9 scénarios. |

#### Vérifications

- `mvnw.cmd -q -DskipTests compile` / `test-compile` : BUILD SUCCESS.
- `DashboardIntegrationTest` : **9/9 PASS** (agrégats réels, budget, indicateurs, zones, séries/périodes, profils/filtres, périmètres inter-utilisateurs, RBAC, exports).
- `RbacSeedInvariantsTest` : **4/4 PASS** (permissions V58 conformes, ADMIN technique).
- `mvnw.cmd -B verify` : **BUILD SUCCESS**, **347 tests**, 0 échec, 0 erreur.
- Flyway : V57 → **V58** → **V59** (mappings de profils complétés).
- OpenAPI régénéré depuis `/v3/api-docs` : **299 paths, 447 schémas**.

#### Écarts restants

- Financement obtenu non modélisé (`NOT_AVAILABLE`).
- Export PDF/XLSX hors scope MVP (CSV/JSON).
- Pas de snapshot persistant ni cache ; index V58 en place.

---

### 3.14quinquies M7-FINAL — Finalisation du module M7 Évaluations et recommandations (2026-12-06)

Finalisation de M7 pour couvrir tout le cycle : planification, réalisation, validation, publication, suivi réel des recommandations jusqu'à leur mise en œuvre et leur clôture. Migrations **V60/V61** strictement additives (V28/V29 inchangées).

#### Livré

| Domaine | Contenu |
|---|---|
| Évaluation | Projet, type (`INITIALE/MI_PARCOURS/FINALE/IMPACT`), objectif, périmètre, méthodologie, période planifiée et réelle, évaluateur principal, statut, version, auteur de soumission/approbation, horodatages. |
| Workflow | `PLANNED -> DRAFT -> SUBMITTED -> APPROVED -> PUBLISHED` ; `start` depuis `PLANNED` ; soumission contrôlée (période, critère, méthode, questions obligatoires) ; `reject` motivé `SUBMITTED -> DRAFT` ; plan non modifiable après approbation ; publication terminale. |
| Équipe | Table `evaluation_evaluators` (`LEAD/MEMBER/EXPERT/OBSERVER`) ; affectation/modification/retrait ; `lead_evaluator_id` synchronisé avec le rôle `LEAD`. |
| Critères | OCDE-CAD contrôlés, analyse, note (`TRES_FAIBLE..TRES_BON`), valeur 0-5, pondération positive, source de vérification, justification ; score pondéré recalculé. |
| Questions | Types `TEXT/YES_NO/SCALE/NUMBER/DATE/SELECT/MULTI_SELECT`, options, obligatoire, pondération ; réponse typée et justifiée ; réponses bloquées hors `PLANNED/DRAFT`. |
| Méthodes / constats / preuves | Méthodes avec échantillonnage, description et source ; constats avec critère, description, analyse, source, importance (`LOW..CRITICAL`), lien question et recommandation ; preuves par document M10 (UUID souple) ou référence externe. |
| Recommandations | Description, action proposée, priorité (`LOW..CRITICAL`), responsable, échéance, statut, avancement, preuves de mise en œuvre, vérification, clôture, annulation motivée ; lien au constat de la même évaluation. |
| Suivi | `OPEN -> IN_PROGRESS -> IMPLEMENTED -> VERIFIED -> CLOSED` (+ `CANCELLED`) ; `implement` force 100 %, `close` exige `VERIFIED`, états terminaux bloqués ; `recommendation_updates` append-only ; vue transversale filtrée (projet, statut, responsable, retard) et résumé agrégé. |
| Traçabilité / rapport | `evaluation_history` (workflow), rapport complet (score pondéré, critères, questions, méthodes, constats, preuves, équipe, recommandations, historique) et `evaluation_report_versions` (instantané JSONB + version/date/auteur/document). |
| Exports | `GET /evaluations/{id}/export?format=json\|csv\|pdf\|docx` ; JSON/CSV complets ; PDF 1.4 réel sans dépendance externe (Helvetica, pagination, Windows-1252) ; Word réel via Apache POI (`poi-ooxml` 5.3.0) ; `word`/`doc` normalisés en `docx`. |
| Permissions / périmètre | V61 complète les permissions M7 (affectation, démarrage, rejet, historique, rapport, questions/méthodes/constats/preuves, réponse, implémentation, clôture, annulation) et les mappe à `DIR/COORD/CP/SE/SUP` ; ADMIN reste technique. Accès filtré par périmètre projet (`404` hors périmètre). |

#### Corrections M7-FINAL

| ID | Anomalie | Décision |
|---|---|---|
| M7-F1 | Workflow d'évaluation incomplet (pas de démarrage, rejet, historique, rapport versionné). | Transitions complètes, motifs contrôlés, `evaluation_history` et `evaluation_report_versions`. |
| M7-F2 | Pas d'équipe d'évaluateurs ni de synchronisation du lead. | `evaluation_evaluators` + rôles + synchronisation `lead_evaluator_id`. |
| M7-F3 | Critères/questions/méthodes/constats/preuves non enrichis et non modifiables. | Champs complémentaires, types de réponse validés, CRUD complet sous permissions dédiées. |
| M7-F4 | Recommandations sans suivi réel jusqu'à la mise en œuvre. | Workflow `OPEN..CLOSED` (+ `CANCELLED`), avancement, preuves, vérification, clôture et historique. |
| M7-F5 | Exports limités à JSON/CSV et PDF/Word différés. | Exports PDF et DOCX réellement générés, sans nouvelle dépendance. |
| M7-F6 | Test M7 mono-scénario, sans RBAC ni périmètre. | `EvaluationIntegrationTest` réécrit : 8 scénarios contrôlés, restrictions inter-utilisateurs. |

#### Vérifications

- `mvnw.cmd -B -DskipTests compile` : BUILD SUCCESS.
- `EvaluationIntegrationTest` : **8/8 PASS** (workflow, validations, évaluateurs, suivi recommandations, transitions, questions/types, RBAC/périmètre, constat croisé).
- `RbacSeedInvariantsTest` : **4/4 PASS** (V61 conforme, ADMIN technique préservé).
- `mvnw.cmd -B verify` : **BUILD SUCCESS**, **352 tests**, 0 échec, 0 erreur.
- Flyway : V59 → **V60** → **V61** (61 migrations).
- OpenAPI régénéré depuis `/v3/api-docs` : **314 paths, 467 schémas**.
- Exports vérifiés : JSON (`application/json`), CSV (`text/csv`, sections du rapport), PDF (`%PDF-1.4`), DOCX (`PK`).

#### Écarts restants

- Gabarits PDF/Word avancés, signature électronique et moteur de scoring complexe hors scope.
- Lien preuve-document non validé contre M10 (UUID souple par conception).
- Pas de re-publication/versionnement au-delà de la première publication (workflow terminal).
- Notifications de workflow non émises (hors périmètre backend M7).

---

### 3.15 M0-FINAL — Finalisation du socle : révocation immédiate, sessions A-12, MFA et moindre privilège ADMIN (2026-12-05)

Finalisation du Module 0 après les audits M0-M4. Constats : la révocation de session n'agissait que sur le refresh token (access token valide jusqu'à 15 min) ; A-12 n'était que partiellement livré (`revoke-all`) ; les endpoints MFA étaient seulement authentifiés, sans permission dédiée ni limitation ; ADMIN détenait toutes les permissions, y compris les lectures nominatives et documentaires (B-09).

#### Anomalies traitées

| ID | Anomalie | Décision |
|---|---|---|
| M0-F1 | **Révocation différée** : logout/désactivation/revoke-all ne coupaient pas l'access token avant son expiration (15 min). | **Corrigé** — contrôle `sid` à chaque requête (owner + non révoquée + non expirée), sans cache ; échec de vérification ⇒ 401. |
| M0-F2 | **A-12 incomplet** : seul `revoke-all` existait ; pas de liste, pas de révocation ciblée, pas de `revoke-others` ; `revoke-all` seulement authentifié. | **Corrigé** — `GET /auth/sessions`, `DELETE /auth/sessions/{id}` (404 étranger), `POST /auth/sessions/revoke-others`, `revoke-all` sous `session:revoke_own` ; DTO sans secret. |
| M0-F3 | **B-09 non appliqué** : ADMIN lisait bénéficiaires/ménages nominatifs et documents (y compris listes renvoyant des champs nominatifs). | **Corrigé partiellement** — V51 retire 7 permissions de **lecture** ; les écritures et `project:*` sont conservés et soumis à arbitrage. |
| M0-F4 | **MFA insuffisamment protégée** : endpoints en `isAuthenticated()` seulement, aucune limitation de débit, aucun audit d'échec. | **Corrigé** — `mfa:manage_own` sur les 4 endpoints, rate limit 5/5 min (`app.auth.mfa`), audits `MFA_*_FAILED`. |
| M0-F5 | **Pas de test de bout en bout du socle** : révocation, sessions, matrice des 9 rôles, séparation ADMIN non couvertes. | **Corrigé** — `M0SocleSecurityIntegrationTest` (12) + `MfaSecurityIntegrationTest` (2), `JwtAuthenticationFilterTest` étendu (+2). |
| M0-F6 | **Documentation non finalisée** : matrice permissions brouillon, pas d'ADR sur la révocation/séparation ADMIN. | **Corrigé** — ADR-0026, `E8_MATRICE_PERMISSIONS.md` refondue, `E8_RECETTE_INVENTAIRE.md` et cadrage M0 §13 à jour. |
| M0-F7 | **Bug latent M2 révélé** : `deleteResult` laissait des hypothèses gérées référencer un résultat supprimé ; le nouveau contrôle de session déclenchait le flush et renvoyait 401 au lieu de 404. | **Corrigé** — suppression explicite des hypothèses avant le résultat, alignée sur `ON DELETE CASCADE`. |

#### Corrections livrées

| Élément | Fichier |
|---|---|
| Contrôle de session actif + exemption logout | `src/main/java/com/ong/se/common/security/JwtAuthenticationFilter.java`, `PermissionEvaluator.java` |
| Requête de session active | `src/main/java/com/ong/se/identity/infrastructure/persistence/AuthSessionRepository.java`, `UserAuthorizationService.java` |
| Endpoints A-12 + révocation auditée | `src/main/java/com/ong/se/identity/api/AuthController.java`, `application/AuthService.java`, `api/dto/SessionView.java` |
| MFA : permission + rate limit + audit | `src/main/java/com/ong/se/identity/api/MfaController.java`, `application/MfaService.java`, `application/AuthProperties.java` |
| Retrait ADMIN (B-09) | `src/main/resources/db/migration/V51__restrict_admin_read_permissions.sql` |
| Correctif M2 | `src/main/java/com/ong/se/logframe/application/LogframeService.java` |
| Tests socle | `src/test/java/com/ong/se/identity/M0SocleSecurityIntegrationTest.java`, `MfaSecurityIntegrationTest.java`, `common/security/JwtAuthenticationFilterTest.java` |
| Tests adaptés ADMIN→ADMIN+SE / V51 | `BeneficiaryIntegrationTest`, `ErasureIntegrationTest`, `DocumentIntegrationTest`, `RbacSeedInvariantsTest`, `FlywayMigrationIntegrationTest`, `SeBackendApplicationTests`, `AuthTestSupport` |
| ADR / recette / cadrage | `docs/adr/ADR-0026-...md`, `docs/adr/README.md`, `E8_MATRICE_PERMISSIONS.md`, `E8_RECETTE_INVENTAIRE.md`, `MODULE_0_CADRAGE.md` §13 |

**Preuves d'exécution (2026-12-05) :**

| Vérification | Résultat |
|---|---|
| `mvnw.cmd -B verify` | `BUILD SUCCESS`, **291 tests**, 0 échec, 0 erreur, jar empaqueté (275 + 14 socle + 2 filtre). |
| `M0SocleSecurityIntegrationTest` | 12/12 PASS. |
| `MfaSecurityIntegrationTest` | 2/2 PASS. |
| `JwtAuthenticationFilterTest` | 12/12 PASS. |
| `LogframeIntegrationTest` | 6/6 PASS après correctif M2. |
| Migrations | 51 migrations appliquées (V51 courante). |

#### Écarts restants après M0-FINAL

- `project:read`/`project:manage` ADMIN vs B-09 « détails des projets » — arbitrage (M0-A1 plus récent).
- Écritures ADMIN (`beneficiary:create/update/...`, `household:create/update/...`, `document:create/update/...`) renvoyant des vues nominatives — arbitrage.
- Masquage par défaut des listes hors `read_nominative` (M8-V01) non implémenté.
- Périmètre `audit:read` (global vs organisation) — ADR-0014.
- `must_change_password` non forcé côté API (B-04).
- Secrets : mot de passe DB par défaut en clair, secret TOTP en clair (V48), `recovery_code_hashes` inutilisé.
- Délégations : permission dédiée + tests (M0-A3) ; A-13 appareils non livré.
- Doublon `settings:*`/`setting:*` conservé (M0-A6).

**Statut final du lot : `TESTÉ`** — révocation immédiate, A-12, MFA durcie, V51, 291 tests verts.

### 3.16 M0-ARBITRAGES — Application des 8 arbitrages de finalisation (2026-12-05)

Les 8 arbitrages validés par l'utilisateur le 2026-12-05 sont appliqués via la migration **V52** et couverts par une suite dédiée. Aucune migration appliquée n'a été modifiée.

| # | Arbitrage | Décision appliquée | Preuve / fichiers |
|---|---|---|---|
| 1 | ADMIN / projets | `project:read_metadata` uniquement (`GET /api/v1/projects/metadata`) ; aucun accès métier projet/activités/budgets/résultats/indicateurs/bénéficiaires/documents | V52 ; `ProjectMetadataView`, `ProjectService.listMetadata`, `ProjectController` ; `Module0ArbitrationsIntegrationTest` |
| 2 | Écritures ADMIN | Aucun `create/update/delete` bénéficiaire, ménage, document ; aucun accès indirect | V52 ; whitelist ADMIN ; `M0SocleSecurityIntegrationTest` (403 écritures) |
| 3 | Masquage M8-V01 | Sans `read_nominative`, listes/recherches/détails/exports/tableaux de bord et réponses indirectes non nominatifs (`***`), masquage backend | `BeneficiaryService`, `BeneficiaryController` ; tests masquage détail + liste |
| 4 | Audit | ADMIN `audit:read_all` global ; DIR `audit:read` limité à son organisation ; accès interorg testés ; ADMIN ne peut modifier/supprimer | V52 (`audit_events.organization_id` + backfill + index) ; `AuditService`, `AuditController` ; tests cloisonnement + immuabilité |
| 5 | `must_change_password` | Blocage 403 `PASSWORD_CHANGE_REQUIRED` des routes métier/administration ; `change-password`, `logout`, `me` autorisés ; flag `false` + date après succès ; cache invalidé | `JwtAuthenticationFilter`, `AuthorizationSnapshot`, `UserAuthorizationService`, `PasswordService` ; test déblocage |
| 6 | Secrets | `DB_PASSWORD` sans défaut ; `ProductionSecretValidator` refuse `prod` si secret absent/dangereux ; TOTP chiffré AES-GCM (clé hors base) ; `recovery_code_hashes` hachés, usage unique, invalidation après usage | `SecretCipher`, `ProductionSecretValidator`, `MfaService`, `application.yml` ; test TOTP chiffré + code de secours |
| 7 | BAIL | `reference:read` uniquement ; aucun accès projet tant que le partage A1.2 n'est pas défini | V52 (retrait `project:*` BAIL) ; tests RBAC + 403 endpoints |
| 8 | Délégations | Reportées P1 ; aucune permission active ; flag `app.features.delegations-enabled=false` → 501 `NOT_IMPLEMENTED` | `ApprovalDelegationService`, `application.yml` ; test 501 |

#### Corrections livrées

| Élément | Fichier |
|---|---|
| Migration des arbitrages | `src/main/resources/db/migration/V52__module0_arbitrations_scope.sql` |
| Codes d'erreur | `src/main/java/com/ong/se/common/error/ErrorCode.java` (`PASSWORD_CHANGE_REQUIRED`, `NOT_IMPLEMENTED`) |
| Blocage `must_change_password` | `common/security/JwtAuthenticationFilter.java`, `AuthorizationSnapshot.java` |
| Secrets / production | `common/security/SecretCipher.java`, `ProductionSecretValidator.java`, `application.yml` |
| MFA / codes de secours | `identity/application/MfaService.java`, `AuthService.java` |
| Audit par organisation | `audit/AuditService.java`, `audit/domain/AuditEvent.java`, `identity/api/AuditController.java` |
| Masquage M8-V01 | `beneficiary/application/BeneficiaryService.java`, `beneficiary/api/BeneficiaryController.java`, `DuplicateCaseRepository.java` |
| Métadonnées projet ADMIN | `project/api/ProjectController.java`, `project/application/ProjectService.java`, `project/api/dto/ProjectMetadataView.java` |
| Délégations P1 | `identity/application/ApprovalDelegationService.java` |
| Tests | `identity/Module0ArbitrationsIntegrationTest.java` (9), `M0SocleSecurityIntegrationTest`, `RbacSeedInvariantsTest`, `AuthTestSupport`, tests métier migrés ADMIN→opérationnel, `FlywayMigrationIntegrationTest`, `SeBackendApplicationTests`, `ReferenceDataSeedIntegrationTest`, `TransversalIntegrationTest` |
| Documentation | ADR-0026 §5–§9 + arbitrages résolus, `E8_MATRICE_PERMISSIONS.md`, `E8_RECETTE_INVENTAIRE.md`, `MODULE_0_CADRAGE.md` §13, ce suivi |

**Preuves d'exécution (2026-12-05) :**

| Vérification | Résultat |
|---|---|
| `mvnw.cmd -B verify` | `BUILD SUCCESS`, **301 tests**, 0 échec, 0 erreur. |
| `Module0ArbitrationsIntegrationTest` | 9/9 PASS. |
| `M0SocleSecurityIntegrationTest` / `MfaIntegrationTest` | PASS. |
| `RbacSeedInvariantsTest` | ADMIN ⊆ whitelist technique, DIR audit organisation, BAIL sans projet. |
| Migrations | **52 migrations** appliquées (V52 courante). |

**Statut final du lot : `TESTÉ`** — 8 arbitrages appliqués, 301 tests verts, documentation alignée. Aucun résidu bloquant sur le périmètre Module 0.

---

### 3.17 M1-E5 — Finalisation du module M1 Projets et programmes (2026-12-05)

Finalisation complète du module M1 sans réécriture d'architecture, via la migration additive **V53** et des tests d'intégration dédiés. Objectif : permettre de créer, compléter, financer, localiser, organiser, approuver, démarrer, suivre et clôturer un projet d'ONG.

| # | Élément | Contenu | Preuve / fichiers |
|---|---|---|---|
| 1 | Migration | `V53__finalize_m1_projects_donors_partners.sql` : colonnes bailleurs/partenaires/projets, reprises, index zones, permissions `project:start/return/reject` | Flyway 53 migrations, `ddl-auto=validate` |
| 2 | Fiche projet | `general_objective`, `beneficiaries_target`, `created_by`, `started_at` ; brouillon incomplet autorisé ; fiche modifiable uniquement en `EN_PREPARATION` | `ProjectRef`, `CreateProjectRequest`, `UpdateProjectRequest`, `ProjectDetail`, `ProjectService` |
| 3 | Soumission RG-03 | Devise, objectif général, au moins un objectif, au moins une zone, budget, dates et bailleur exigés | `ProjectService.submit` ; `ProjectIntegrationTest` |
| 4 | Workflow | `/start` (`APPROUVE`→`EN_COURS`, `startedAt`), `/return` et `/reject` (`SOUMIS`→`EN_PREPARATION`, motif obligatoire, actions `PROJECT_RETURNED`/`PROJECT_REJECTED` distinctes) | `ProjectController`, `ProjectService` ; tests dédiés |
| 5 | Bailleurs | `DonorService` + `/api/v1/donors` : CRUD, types, unicité de code par organisation, archivage/restauration, blocage si projets non clôturés, scoping | `DonorController`, `DonorService`, `DonorIntegrationTest` 3/3 |
| 6 | Partenaires | `Partner` typé (`IMPLEMENTATION`/`INSTITUTIONAL`/`OTHER`), `organization_id`, CRUD paginé, unicité, archivage/restauration, blocage si liens actifs, scoping, liens projet conservés | `PartnerService`, `PartnerController`, `PartnerIntegrationTest` 7/7 |
| 7 | Zones | Multi-niveaux région→département→commune→village ; stockage du niveau le plus profond ; contrôle des ancêtres fournis ; déduplication ; filtres liste par niveau | `ProjectZoneInput`, `ProjectZoneView`, `ProjectService.buildZone/zoneFilter` ; `ProjectStructureIntegrationTest` |
| 8 | Affectations | Responsable/équipe/activités : utilisateur obligatoirement dans l'organisation du projet, zone limitée au projet, dates contrôlées | `ProjectService.assignTeam`, `ProjectService.assignActivity` |
| 9 | Documents | `GET /projects/{id}/documents` exposé via `DocumentService.list` sous `document:read` | `ProjectController` |
| 10 | Tests | `DonorIntegrationTest` (3), `PartnerIntegrationTest` (7), `ProjectIntegrationTest` (13), `ProjectStructureIntegrationTest` (5) ; suite complète **315 tests verts** | `mvnw.cmd -B verify` |

**Points d'arbitrage résolus :** M1-V02 (Donor/Partner séparés), M1-A5 (`partners.organization_id`), RG-01 conservé sans statut `REJETE` (retour/rejet = `EN_PREPARATION` + historique), permissions `project:start/return/reject` limitées aux rôles opérationnels.

**Statut final du lot : `TESTÉ`** — 315 tests verts, documentation alignée, aucune régression.

---

## 4. Décisions bloquantes — état

Toutes les décisions ci-dessous ont été **validées le 2026-11-30** et sont intégrées au cadrage et aux ADR. B-01 à B-04, B-07 et B-13 sont appliquées en E2 ; B-05, B-06 et B-14 le sont déjà dans le socle E1.

| ID | Sujet | Décision retenue | Statut |
|---|---|---|---|
| B-01 | Modèle d'organisation | Table `organizations` minimale, mono-tenant par défaut | Validé le 2026-11-30 |
| B-02 | Représentation des zones | Référentiels normalisés `regions → departments → communes → villages`, une seule zone par affectation | Validé le 2026-11-30 |
| B-03 | Ancrage projet | Table `projects` minimale comme ancre de périmètre, sans API métier | Validé le 2026-11-30 |
| B-04 | Création de compte | Mot de passe temporaire + changement obligatoire (MVP), invitations en P1 | Validé le 2026-11-30 |
| B-05 | Transport du refresh token | Body JSON, API-first, pas de cookie, CSRF désactivé et justifié | Validé le 2026-11-30 — appliqué en E1 (CSRF off) |
| B-06 | Algorithme JWT | RS256, clés hors dépôt, `kid`, rotation documentée | Validé le 2026-11-30 |
| B-07 | Permissions administrables | Catalogue en lecture seule seedé, rôles système protégés | Validé le 2026-11-30 |
| B-08 | Statut via `PATCH /users` | Statut modifiable uniquement par commandes dédiées | Validé le 2026-11-30 |
| B-09 | Accès ADMIN aux métadonnées projet | Permission bornée `project:read_metadata`, sans accès métier | Validé le 2026-11-30 |
| B-10 | Dernier administrateur | Invariant : impossible de retirer le dernier porteur du droit d'administration des rôles | Validé le 2026-11-30 |
| B-11 | MFA | Reporté en P1 après E8 | Validé le 2026-11-30 — hors lot socle |
| B-12 | Politique 403/404 | 403 droit manquant sur ressource connue ; 404 hors périmètre/inconnue | Validé le 2026-11-30 |
| B-13 | Codes de rôles | `ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL` | Validé le 2026-11-30 |
| B-14 | Package / nommage | `com.ong.se` | Validé le 2026-11-30 — appliqué en E1 |

**Décisions validées : E1 et E2 sont acceptés ; E3 peut démarrer.**

---

## 5. Périmètre fonctionnel visé par le Module 0

### 5.1 Inclus

- Conventions communes : enveloppe `data`/`meta`, pagination 0-based avec taille plafonnée, tri sur liste blanche, erreurs RFC 9457 avec code applicatif et `fieldErrors`, `requestId`/`correlationId`, horodatage UTC.
- Authentification : login, refresh rotatif, logout, forgot/reset/change password, `me`.
- Sécurité : JWT court, refresh opaque haché, rate limiting, verrouillage temporaire, CORS restrictif, aucun secret dans les logs.
- RBAC : multi-rôles, affectations contextualisées organisation/projet/zone, refus par défaut, ADMIN sans accès nominatif.
- Administration : utilisateurs, rôles, permissions, affectations, activation/désactivation/déverrouillage.
- Audit append-only : connexions, échecs, changements de rôles/permissions/comptes, consultation.
- Référentiels géographiques en lecture (dépendance de périmètre).
- Santé : `GET /api/v1/health` public minimal + actuator restreint.

### 5.2 Explicitement hors lot

- Modules métier M1–M10 (projets détaillés, bénéficiaires, indicateurs, collecte, rapports…).
- Import/administration des référentiels géographiques.
- Bailleurs/partenaires, notifications, paramètres applicatifs, privacy/HAPDP.
- Invitations, appareils, MFA, délégations (E9/P1).
- Idempotence offline (`Idempotency-Key`), prévue plus tard.

---

## 6. Contrats API prévus (socle)

| Groupe | Endpoints | Lot |
|---|---|---|
| Auth | `POST /auth/login`, `POST /auth/refresh`, `POST /auth/logout`, `POST /auth/forgot-password`, `POST /auth/reset-password`, `POST /auth/change-password`, `GET /auth/me` | E3/E4 |
| Utilisateurs | `GET/POST /users`, `GET/PATCH /users/{userId}`, `POST /users/{id}/activate`, `POST /users/{id}/deactivate`, `POST /users/{id}/unlock` | E6 |
| Affectations | `POST /users/{id}/roles`, `DELETE /users/{id}/roles/{assignmentId}` | E6 |
| Rôles | `GET/POST /roles`, `GET/PATCH /roles/{roleId}`, `PUT /roles/{roleId}/permissions` | E6 |
| Permissions | `GET /permissions` | E6 |
| Audit | `GET /audit`, `GET /audit/{eventId}` | E7 |
| Référentiels | `GET` régions / départements / communes / villages | **Non livré en E5** (lot autorisation) — **À ARBITRER** : E6 ou lot dédié ; écriture/import ⇒ X-02 (HORS LOT/P1) |
| Santé | `GET /api/v1/health` | E1 |
| P1 (hors socle) | invitations, appareils (A-13), délégations | E9 — **sessions et MFA livrés par M0-FINAL** (`/auth/sessions`, `/auth/mfa`, révocation immédiate) |

Conventions : préfixe `/api/v1`, enveloppe `data`/`meta`, pagination dès la page 0, tri sur liste blanche, erreurs RFC 9457, verrouillage optimiste (`version` / `If-Match` → 409).

---

## 7. Migrations Flyway prévues

| Version | Fichier | Objet |
|---|---|---|
| V1 | `V1__create_organizations.sql` | Organisations |
| V2 | `V2__create_reference_geography.sql` | Régions, départements, communes, villages |
| V3 | `V3__create_projects_scope_anchor.sql` | Table `projects` minimale (ancre) |
| V4 | `V4__create_users.sql` | Utilisateurs |
| V5 | `V5__create_roles_permissions.sql` | Rôles, permissions, liaison |
| V6 | `V6__create_user_role_assignments.sql` | Affectations contextualisées |
| V7 | `V7__create_auth_sessions_refresh_tokens.sql` | Sessions et refresh tokens |
| V8 | `V8__create_password_reset_tokens.sql` | Jetons de reset |
| V9 | `V9__create_login_attempts.sql` | Tentatives de connexion |
| V10 | `V10__create_audit_events.sql` | Journal d'audit |
| V11 | `V11__create_audit_immutability.sql` | Trigger append-only |
| V12 | `V12__seed_permissions.sql` | Catalogue des permissions |
| V13 | `V13__seed_system_roles.sql` | Rôles système + matrice |
| V14 | `V14__create_indexes_and_constraints.sql` | Index et contraintes complémentaires |
| V52 | `V52__module0_arbitrations_scope.sql` | Arbitrages Module 0 (scope ADMIN/BAIL/audit, `must_change_password`) |
| V53 | `V53__finalize_m1_projects_donors_partners.sql` | Finalisation M1 (bailleurs, partenaires, champs projet, zones, permissions start/return/reject) |

Règles : `ddl-auto=validate` (jamais `update`/`create`), aucune migration appliquée réécrite, sauvegarde `pg_dump` avant migration, rollback = restauration ou migration corrective forward-only. Aucun secret ni compte réel dans les migrations ; bootstrap admin par commande documentée.

**État E2 :** toutes les migrations **V1–V14 sont appliquées et testées** sur base vide PostgreSQL 18.4. Les seeds V12/V13 sont versionnés et ne doivent plus être modifiés ; toute évolution passe par V15+.

---

## 8. Tests et qualité — état

| Élément | État |
|---|---|
| Compilation | `mvnw verify` OK : `BUILD SUCCESS`, **315 tests** (socle E1-E7 + modules M1-M11 + durcissement + annexes + audits M0/M1/M2/M3/M4 + M0-FINAL + M0-ARBITRAGES + M1-FINAL), 0 échec, 0 erreur, jar empaqueté (2026-12-05). |
| Tests E1 | 24 tests : `PageRequestFactoryTest` (5), `ProblemDetailsFactoryTest` (2), `RequestContextFilterTest` (4), `SortWhitelistTest` (6), `HealthControllerIntegrationTest` (4), `SeBackendApplicationTests` (3). |
| Tests E2 | 19 tests : `FlywayMigrationIntegrationTest` (3), `ReferenceDataSeedIntegrationTest` (5), `SchemaConstraintIntegrationTest` (6), `IdentityModelIntegrationTest` (2), `BootstrapAdminIntegrationTest` (3). |
| Tests E3 | 37 tests : `JwtKeyLoaderTest` (6), `JwtAuthenticationFilterTest` (7), `InMemoryRateLimiterTest` (6), `TokenHasherTest` (5), `AuthLoginIntegrationTest` (7), `AuthRefreshIntegrationTest` (6). |
| Tests E4 | 28 tests : `PasswordPolicyTest` (5), `AuthLogoutIntegrationTest` (4), `PasswordChangeIntegrationTest` (4), `PasswordResetIntegrationTest` (6), `ForgotPasswordMailDisabledIntegrationTest` (2), `MeIntegrationTest` (3), `AuthOpenApiDocumentationIntegrationTest` (4). |
| Tests E5 | 21 tests ajoutés : `JwtAuthenticationFilterTest` (+3 → 10), `AuthorizationEnforcementIntegrationTest` (10), `PerimeterScopeGuardIntegrationTest` (3), `RbacSeedInvariantsTest` (3), `ZoneScopeTest` (2). |
| Tests E6 | 47 tests ajoutés : `UserAdministrationIntegrationTest` (17), `RoleAssignmentIntegrationTest` (8), `RoleAdministrationIntegrationTest` (9), `LastRoleAdministratorInvariantTest` (6), `PermissionCatalogIntegrationTest` (2), `AdminOpenApiDocumentationIntegrationTest` (5). |
| Tests E7 | 7 tests ajoutés : `AuditIntegrationTest` (7) ; `AdminOpenApiDocumentationIntegrationTest` étendu (+1, total 6). |
| Intégration | Un unique conteneur PostgreSQL `postgres:18.4-alpine` démarré pour la JVM de test (`PostgresIntegrationTest`, propriétés dynamiques) ; `ddl-auto=validate` vérifie le schéma Flyway à chaque contexte. |
| Couverture cible | Priorité aux règles de sécurité (auth, RBAC, périmètres, audit) à partir de E3/E5 ; mesure à instrumenter en E8. |
| Outils en place | JUnit 5, Mockito, Spring Boot Test, MockMvc, Testcontainers PostgreSQL. |
| Definition of Done | Compile + tests verts + OpenAPI + audit + mise à jour de ce fichier, dans le même commit. |

**Vérifications manuelles E1 (2026-11-30) :** health 200 avec enveloppe ; `GET /api/v1/users` sans jeton → 401 `application/problem+json` (`UNAUTHENTICATED`) ; `/v3/api-docs` → 200 ; Flyway V1 `success=t` sur base vide.

**Vérifications E2 (2026-11-30) :** 14 migrations appliquées en base vide ; schéma validé par Hibernate ; contraintes d'unicité, de zone, de token et d'immuabilité d'audit refusées correctement ; 23 permissions / 9 rôles / 70 liens ; bootstrap idempotent et audit sans secret.

**Vérifications E3 (2026-12-01) :** 80 tests verts dont 13 tests d'intégration MockMvc sur `POST /auth/login` et `POST /auth/refresh` (jetons, neutralisation des échecs, verrouillage, rotation, réutilisation, expiration, session révoquée, 429) ; aucune écriture ni log contenant un mot de passe ou un jeton (assertions dédiées).

**Vérifications E4 (2026-12-01) :** 108 tests verts dont 23 tests d'intégration MockMvc sur logout, changement, récupération, `GET /auth/me` et documentation (révocation des sessions, neutralité de la réponse, hachage du jeton, usage unique, expiration, 429, 503 sans SMTP, OpenAPI N-09) ; 5 tests unitaires de politique N-01 ; le code principal ne contient aucun secret (revue du diff avant commit).

**Vérifications E5 (2026-12-01) :** 129 tests verts (+21) dont 13 tests d'intégration d'autorisation de bout en bout (chaîne `@PreAuthorize` 401/403/200, périmètres organisation/projet/zone, 404 anti-énumération corps identique, cache `authz_version` + invalidation + récupération par refresh, comptes inconnus/désactivés) et 3 tests d'invariants RBAC (ADMIN sans nominatif, AGENT au plus petit privilège) ; la sonde de contrôle vit uniquement dans `src/test` ; revue du diff : aucun secret, aucun endpoint de production ajouté.

**Vérifications E6 (2026-12-01) :** 176 tests verts (+47) dont 21 tests d'intégration d'administration de bout en bout (`UserAdministrationIntegrationTest`, `RoleAssignmentIntegrationTest`, `RoleAdministrationIntegrationTest`), 6 tests d'invariants B-10, 2 tests de catalogue de permissions, 5 tests de documentation OpenAPI admin ; ADR-0013 ; revue du diff : aucun secret, aucun endpoint de production au-delà des 15 endpoints d'administration, aucune donnée nominative dans l'audit.

**Vérifications E7 (2026-12-01) :** 184 tests verts (+8) dont 7 tests d'intégration d'audit (`AuditIntegrationTest` : 401/403 RBAC `audit:read`, filtres action/outcome, tri invalide 400, détail 200/404) et extension OpenAPI admin (+1) ; ADR-0014 ; aucune opération d'écriture exposée ; consultation en lecture seule, DTO minimisé (D-05).

**Vérifications M0-AUDIT (2026-12-05) :** 250 tests verts (+7) dont `ProjectShareIntegrationTest` (4 : lifecycle partage 201/200/409/204, 403 sans `project:manage`, 401 sans jeton, 404 hors périmètre et inconnu) et `ErasureIntegrationTest` (3 : flux PENDING→APPROVED→EXECUTED avec anonymisation contrôlée, 403/401, 404) ; V49 appliquée sur la base locale au démarrage réel (`now at version v49`) ; export `docs/openapi/openapi.json` régénéré (252 paths) ; `README.md`/`ARCHITECTURE.md` alignés sur M0-M11. Aucune sécurité désactivée : les tests exercent bien les refus 401/403/404.

**Vérifications M1-AUDIT (2026-12-05) :** 258 tests verts (+8) dont `PartnerIntegrationTest` (4 : lifecycle partenaires/lien projet, 403 sans `project:update`, 401, **404 hors périmètre sur les 4 opérations projet** = non-régression de la correction IDOR M1-A1, 404 inconnu) et `BudgetIntegrationTest` (4 : lifecycle 201/200 avec doublon 409, 403 sans `budget:*`, 401, 404 hors périmètre/inconnu) ; correction `PartnerService` (ajout `scopeGuard.requireProject`) ; export OpenAPI régénéré (252 paths, contrat HTTP inchangé).

**Vérifications M2-AUDIT (2026-12-05) :** 261 tests verts (+3) : `LogframeIntegrationTest` 6/6 PASS — 403 create/validate/publish/export sans permission dans la même organisation, **404 périmètre projet** (admin étranger sur 5 opérations), couverture nominale 200 des 7 endpoints non testés (list, détail, PATCH/DELETE résultat, liens indicateurs/risques, GET/PATCH hypothèses, export json) ; 18/18 endpoints M2 protégés et `LogframeService` sous `ScopeGuard` vérifiés par inventaire ; recette M2 et note de cadrage M0 alignées.

**Vérifications M3-AUDIT (2026-12-05) :** 266 tests verts (+5) : `IndicatorIntegrationTest` 6/6 PASS — couverture nominale 200 des 7 endpoints non testés (GET désagrégations/réalisations/détail réalisation, recalculate CALCULATED taux 80 %, PATCH cible, DELETE cible désactivée, reject 400 sans motif puis REJECTED), **403 isolés** (même organisation, aucun rôle) sur 19 opérations M3 + 401 sans jeton, **404 périmètre** (admin étranger sur 19 opérations + liste vide 200), **périmètre projet** (affectation limitée : liste filtrée sur le projet d'affectation, 404 sur accès directs, accès au projet d'affectation préservé) ; `ProjectIntegrationTest` 9/9 PASS (+1 : liste projet filtrée par affectation projet — M1-A7) ; corrections `IndicatorService.list` et `ProjectService.list` ; note `indicator:manage`/`target:manage` alignée dans le cadrage M0 §3.3 ; recette M3 actualisée. Contrat OpenAPI inchangé (aucun endpoint/schéma modifié) — régénération non requise. Aucune migration requise.

**Vérifications M4-AUDIT (2026-12-05) :** 275 tests verts (+9) : `CollectionIntegrationTest` 13/13 PASS — couverture nominale 200 des **17 endpoints non testés** (liste forms, GET/PATCH formulaire, PATCH/DELETE question, versions, offline-package, listes/détail soumissions, PATCH draft v2, request-correction 400→A_CORRIGER, corrections, reject 400→REJETEE, `GET /sync/status`, upload-init/chunks/complete, stub imports 400), **403 isolés** (même organisation, aucun rôle) sur les **32 opérations** M4 + 401, **404 périmètre** (admin étranger : formulaires/soumissions dont le nouveau filtre `formId`, listes vides 200, sync REJECTED sans `serverId` ni receipt, attachments étrangers), **périmètre projet** (SE affecté : listes filtrées, 404 sur accès directs, accès au projet d'affectation préservé), **oracles/IDOR** (clientUuid étranger → 404 masqué vs 409 même projet, `sync/status` filtré org+projet avec device étranger en liste vide, `sync/batch` sans fuite de `serverId` — contenu de réponse vérifié contre l'ID étranger, attachments au propriétaire `createdBy`), **séparation des tâches** (créateur bloqué 403 en validation finale, autre validateur 200) ; corrections `FormService.list`, `SubmissionService.list`/`create`, `SyncService.processItem`/`status`, `AttachmentController` ; **migration V50** (`sync_receipts.project_id` + backfill) et compteurs Flyway V49→V50 ; note `form:manage`/`submission:validate_n1/n2` alignée dans le cadrage M0 §3.3 ; recette M4 actualisée. Contrat OpenAPI inchangé (aucun endpoint/schéma modifié — la colonne V50 est interne) — régénération non requise.

**Vérifications M0-FINAL (2026-12-05) :** 291 tests verts (+16) : `M0SocleSecurityIntegrationTest` 12/12 (logout/revoke-all/expiration/désactivation ⇒ 401 immédiat, `sid` étranger ⇒ 401, liste des sessions sans secret, `revoke-others`, DELETE ciblé idempotent, DELETE étranger 404, ADMIN 403 sur listes/détails bénéficiaires et documents, 9 rôles × `/me`+`/sessions`) ; `MfaSecurityIntegrationTest` 2/2 (403 sans `mfa:manage_own`, 6e vérification 429) ; `JwtAuthenticationFilterTest` 12/12 ; `RbacSeedInvariantsTest` ; `FlywayMigrationIntegrationTest` et `SeBackendApplicationTests` à V51. **V51** appliquée (51 migrations). Correctif M2 `deleteResult` validé par `LogframeIntegrationTest` 6/6. ADR-0026, matrice et recette E8 refondues, cadrage M0 §13 ajouté.

**Vérifications M0-ARBITRAGES (2026-12-05) :** 301 tests verts (+10) : `Module0ArbitrationsIntegrationTest` 9/9 (ADMIN `project:read_metadata` OK / `GET`+`POST /projects` 403 ; BAIL sans projet ; masquage M8 détail+liste ; `must_change_password` 403 puis déblocage ; audit DIR cloisonné / ADMIN global ; audit immuable update/delete ; délégations 501 ; TOTP chiffré + code de secours usage unique) ; `RbacSeedInvariantsTest` réécrit (ADMIN ⊆ whitelist technique et ∩ métier = ∅, DIR `audit:read` sans `audit:read_all`, BAIL sans `project:*`) ; `M0SocleSecurityIntegrationTest` (écritures ADMIN 403) ; tests métier migrés vers utilisateur opérationnel multi-rôles ; compteurs Flyway V51→**V52**. Aucune sécurité désactivée.

**Vérifications M1-FINAL (2026-12-05) :** 315 tests verts (+14) : `DonorIntegrationTest` 3/3 (CRUD/unicité insensible à la casse/archivage/restauration, archivage bloqué si projet non clôturé, 404 hors organisation) ; `PartnerIntegrationTest` 7/7 (CRUD typé/unicité par organisation, archivage bloqué par lien actif puis autorisé après retrait, scoping 404, liens projet, RBAC/périmètre) ; `ProjectIntegrationTest` 13/13 (workflow complet dont `start`/`return`/`reject`, RG-03, zones obligatoires, fiche non modifiable après soumission) ; `ProjectStructureIntegrationTest` 5/5 (village + ancêtres → niveau `VILLAGE`, chaîne incohérente 400, doublons dédupliqués, filtres région/département/commune/village, vidage des zones) ; compteurs Flyway V52→**V53**. Aucune sécurité désactivée.

---

## 9. Risques et points ouverts

| Risque / point | Impact | Action |
|---|---|---|
| Décisions B-01 à B-14 | **Levé** : validées le 2026-11-30 ; B-06 appliquée en E3 (RS256, clés hors dépôt, `kid`, rotation documentée) ; **B-12 (403/404) appliquée en E5** (`ScopeGuard` 404 masqué, `@PreAuthorize` 403). | B-10 (dernier admin) appliqué en E6 (RB-10 + audit FAILURE). |
| Dépôt Git | **Levé** : E0, E1, E2, E4, E5, E6 commités et validés ; E3 commité (`3ba7730`) mais en attente de revue. | Maintenir la règle « même commit » code + suivi. |
| Matrice de permissions | **Levée** : seed V12/V13 + V49 + V51 + **V52** ; ADMIN strictement technique (whitelist 34 permissions, `project:read_metadata` seul), DIR `audit:read` organisation, BAIL `reference:read` seul, `audit:read_all` ADMIN. | État réel documenté dans `docs/recette/E8_MATRICE_PERMISSIONS.md` (arbitrages résolus) — ADR-0026. Toute évolution par migration V54+. |
| Bootstrap admin | Compte initial sans mot de passe par défaut : dépend de `BOOTSTRAP_*`. | Fournir les variables via secrets d'environnement, exécuter une fois, changer le mot de passe. |
| Compatibilité Spring Boot 4.2.0 / Springdoc 3.2.1 / Jackson 3 / Security 7 | **Levé en E1/E2** : démarrage réel, mapping JPA et tests verts. | Surveiller les montées de version mineures. |
| Docker/Testcontainers | **Levé** : Docker 29.7.2, conteneur singleton `postgres:18.4-alpine`. | Garder l'image figée en CI. |
| Absence de fournisseur SMTP | Récupération de mot de passe indisponible en réel (503 explicite et testé, comportement voulu) ; invitations P1 également concernées | **Partiellement levé en E4** : port `PasswordResetMailer` + SMTP configurable (`app.mail.*`) livré ; fournir un SMTP de dev/staging pour la recette et ne jamais logger les jetons. |
| Déni-liste de mots de passe compromis locale | Couverture statique : les fuites récentes ne sont pas couvertes | **Levé partiellement** (ADR-0010) : `classpath:security/password-denylist.txt` embarquée ; vérification en ligne (HIBP) = **point ouvert E8** — à arbitrer (réseau, politique de données, latence). |
| Invalidation des jetons de reset antérieurs | Une nouvelle demande de récupération marque les jetons non utilisés précédents comme utilisés — hypothèse non prescrite par le catalogue | **À VALIDER** en revue sécurité (ADR-0010 §points) ; comportement testé et auditable. |
| Version PostgreSQL cible | **Figée** : 18.4 (local et Testcontainers). | Aligner la CI. |
| MFA | **Levée** : enroll/verify/disable/status sous `mfa:manage_own`, 5/5 min ; secret TOTP chiffré (AES-GCM, clé hors base) ; 8 codes de secours hachés à usage unique. | Reste P1 : appareils (A-13) et MFA obligatoire globale (`mfaAdminRequired`) configurable. |
| Mot de passe local `postgres` inconnu | Tests manuels hors conteneur impossibles | Utiliser Testcontainers ou un conteneur dédié à credentials explicites. |
| Aucun endpoint d'authentification en E2 | Le socle restait inutilisable fonctionnellement | **Levé en E3/E4** : login, refresh, logout, forgot/reset/change-password et `GET /auth/me` livrés et testés. |
| Clés JWT hors dépôt | Démarrage impossible en prod sans clés ; une clé privée fuite compromet les access tokens émis | Gestion documentée dans `docs/security/JWT_KEYS.md` ; fournir les clés par secrets d'infrastructure ; en cas de fuite : rotation + révocation des sessions. Paire éphémère refusée en profil `prod`. |
| Rate limiting en mémoire (ADR-0009) | En multi-instances, le budget est divisé par instance ; redémarrage = compteurs à zéro | Uniquement si passage à plusieurs instances : nouvel ADR (Redis) ; le verrouillage de compte reste en base. |
| 429 non archivé en base | Perte de trace agrégée des pics d'attaque | Seul un journal WARN ; **À VALIDER** en revue sécurité (cf. §3.5). |
| `deviceInfo.label` non persisté | Champ accepté par le contrat mais sans effet | Report E9 (gestion des appareils) — **À CONFIRMER**. |
| Empreinte SHA-256 sur le refresh token | Choix moins « prudent » qu'Argon2 aux yeux d'un lecteur | Justification dans `TokenHasher` + ADR-0004 ; **À VALIDER** en revue sécurité. |
| RBAC non encore actif sur endpoints protégés | Les jetons sont émis mais aucune règle de droit n'est encore appliquée aux ressources | **Levé en E5** : permissions en autorités + `ScopeGuard` + refus par défaut, exercés par la sonde de test ; application aux endpoints d'E6 (administration livrée) et E7 (audit) via `@PreAuthorize`. |
| Sémantique des périmètres (ADR-0012) | Couverture projet (organisation large ⇒ tous les projets) et zone (hiérarchie descendant) sont des hypothèses structurantes, isolées dans `PerimeterScopeGuard` | **Levé** : arbitrés par la validation E5 du 2026-12-01 ; réouvrir seulement si le métier conteste (évolution localisée à une seule classe). |
| Récupération après `authz_version` périmé | Les anciens jetons deviennent 401 jusqu'au refresh — habitude client à confirmer | **Levé** : 401-stale accepté avec la validation E5 ; à rappeler aux clients d'E6. |
| Contrat `invalidate()` sur les écritures d'autorisation | Une écriture d'`authz_version` sans invalidation laisse l'ancien instantané jusqu'au TTL (30 s) | Appel obligatoire dans E6 (affectations, activation) ; TTL `AUTH_AUTHZ_CACHE_TTL` en filet de sécurité — **levé en revue E6**. |
| Sonde d'autorisation (`_probe`) en sources de test | Contexte Spring dédié (tests légèrement plus lent) ; si elle migrait en `src/main`, elle exposerait un endpoint non documenté | Squelette de test uniquement, jamais empaqueté dans le jar ; revue du diff à chaque commit. |
| Lecture des référentiels géographiques | Contrat §6 prévu en E5 mais non livré (lot centré autorisation) | **À ARBITRER** : E6 ou lot dédié — aucune écriture/import (X-02 HORS LOT). |
| Invalidation des jetons après revocation de session (logout) | **Levé en M0-FINAL** : contrôle `sid` à chaque requête (owner + non révoquée + non expirée), sans cache → 401 immédiat après logout/revoke/désactivation. | Seul `POST /auth/logout` est exempté pour rester idempotent (2e appel = 200, audité `ALREADY_REVOKED`) — ADR-0026. |

---

## 10. Prochaines actions

1. **M0-ARBITRAGES TESTÉ** (2026-12-05) : les 8 arbitrages sont appliqués en **V52** (ADMIN strictement technique et `project:read_metadata`, écritures ADMIN retirées, masquage M8-V01, audit ADMIN global / DIR par organisation, `must_change_password` bloquant, secrets sans défaut + TOTP chiffré + codes de secours, BAIL sans projet, délégations P1/501). ADR-0026, matrice/recette E8 et cadrage M0 alignés ; **301 tests verts**. Aucun résidu bloquant Module 0.
2. **M4-AUDIT TESTÉ** (2026-12-05) : 32/32 endpoints protégés, 5 anomalies de sécurité corrigées, migration **V50**, `CollectionIntegrationTest` 13/13. Résidus M4 : BF-M4-06, `REJETEE` terminal, N1 sans contrôle créateur≠validateur, verrou `clientUuid` par receipt `REJECTED`, stub `POST /imports/collections` (M11), OpenAPI N-09 détaillé, décisions M4-V01..V06.
3. **M1-E5 FINALISÉ** (2026-12-05) : bailleurs/partenaires complets (V53), workflow `start`/`return`/`reject`, zones hiérarchiques, champs projet et RG-03 renforcée ; `DonorIntegrationTest` 3/3, `PartnerIntegrationTest` 7/7, `ProjectIntegrationTest` 13/13, `ProjectStructureIntegrationTest` 5/5 ; suite **315 tests verts**. Résidus non bloquants : OpenAPI N-09 détaillé + régénération, preuve CI stable, RG-31 hors M1.
4. **Résidus E8 acceptés** toujours ouverts hors M1 sauf blocage : CVE CI, backup/restore, perf smoke, stabilisation verify CI.
5. **Audit M5** (exécution) puis M6 à M11 : appliquer la même règle de progression (audit → corrections → tests → documentation → commit) — **ne pas démarrer sans demande utilisateur**.

---

## 11. Journal des modifications

| Date | Lot | Changement | Auteur |
|---|---|---|---|
| 2026-11-30 | E0 | Lecture complète des deux PDF, analyse croisée, création du document de cadrage, des ADR et de ce suivi. Aucun code métier. | Agent |
| 2026-11-30 | E0 | Validation des décisions B-01 à B-14 ; ADR passés en « Accepté » ; `git init` sur `main` et commit `docs(e0)`. | Agent / Utilisateur |
| 2026-11-30 | E1 | Socle technique : POM nettoyé (Boot 4.2.0, Java 21, PostgreSQL, Flyway, Testcontainers, Argon2), profils `application*.yml` + `.env.example`, Flyway V1 `organizations`, enveloppe `data`/`meta`, pagination 0-based plafonnée, tri sur liste blanche, erreurs RFC 9457 (`code`, `requestId`, `timestamp`, `fieldErrors`), filtre `X-Request-Id`/`X-Correlation-Id`, sécurité sans état refus par défaut + CSRF off (B-05) + CORS restrictif, OpenAPI/Swagger, `GET /api/v1/health`, 24 tests dont intégration Testcontainers PostgreSQL 18.4. `mvn verify` vert ; smoke test réel (health 200, 401 RFC 9457, OpenAPI 200, V1 `success=t`). | Agent |
| 2026-11-30 | E2 | Modèle identité : migrations V2–V14 (géographie, projets, users, RBAC, sessions/jetons, reset, tentatives, audit append-only, seeds, index/contraintes) ; entités JPA et repositories par feature ; 23 permissions, 9 rôles système et 70 liens ; bootstrap admin idempotent Argon2id avec mot de passe temporaire et audit sans secret ; conteneur Testcontainers singleton ; 43 tests verts dont migrations base vide, `ddl-auto=validate`, contraintes SQL (email, affectation `NULLS NOT DISTINCT`, zone unique, token unique, audit immuable), seeds, mapping JPA et bootstrap. Aucun endpoint métier. Commit `836e192`. | Agent |
| 2026-11-30 | E2 | **Validation utilisateur de E2.** E3 autorisé. | Utilisateur |
| 2026-12-01 | E3 | Authentification : `POST /api/v1/auth/login` et `POST /api/v1/auth/refresh` (contrat Catalogue p. 5/p. 7, enveloppe `data`/`meta`, `Cache-Control: no-store`) ; JWT RS256 avec `kid`, clés en PEM inline ou fichier monté, refus de démarrage sans clé en profil `prod` ; filtre d'authentification posé avant `UsernamePasswordAuthenticationFilter` ; refresh opaque 256 bits haché SHA-256 avec rotation atomique sous verrou pessimiste et `family_id = session id` ; détection de réutilisation révoquant famille + session (`AUTH_REFRESH_REUSE_DETECTED`) ; réponses neutres `INVALID_CREDENTIALS`/`INVALID_REFRESH_TOKEN` (motif précis en audit et `login_attempts` uniquement), temps de réponse constant ; verrouillage temporaire après N échecs avec remise à zéro après expiration du verrou ; rate limiting en mémoire fenêtre glissante (login 10/5 min, refresh 30/5 min) contrôlé avant toute lecture de base → 429 sans écriture ; audit `AUTH_LOGIN_*` / `AUTH_REFRESH_*` en propagation `MANDATORY` (atomique, aucun secret) ; configuration `app.security.jwt.*` / `app.auth.*` + `.env.example` ; ADR-0009 et `docs/security/JWT_KEYS.md` ; **37 tests E3** ajoutés (clés, filtre JWT, rate limiter, hachage, login MockMvc ×7, refresh MockMvc ×6) → `mvn verify` **80 tests verts**. | Agent |
| 2026-12-01 | E4 | Cycle de vie session et mot de passe : `POST /auth/logout` (A-03, idempotent, révoque session + refresh tokens, audit `AUTH_LOGOUT`) ; `POST /auth/forgot-password` (A-04, réponse neutre identique connu/inconnu, jeton 32 octets haché SHA-256 usage unique 30 min, rate limit email+IP, **503 avant toute lecture sans canal SMTP**, échec d'envoi = 200 neutre + audit `MAIL_SEND_FAILED`) ; `POST /auth/reset-password` (A-05, `401 INVALID_RESET_TOKEN`, politique avant consommation, révoque **toutes** les sessions — N-03) ; `POST /auth/change-password` (A-06, ancien mot de passe exigé, révoque les **autres** sessions en gardant la courante — N-03) ; `GET /auth/me` (A-07, profil + rôles avec périmètre + permissions, aucun secret) ; politique N-01 (`PasswordPolicy` : 12 car. min, 200 max, pas de composition, déni-liste embarquée `security/password-denylist.txt`) ; port mail `PasswordResetMailer`/`SmtpPasswordResetMailer` + `app.mail.*` + `.env.example` ; `ClientInfo` factorisé ; OpenAPI N-09 (`@Tag`/`@Operation`/`@ApiResponses` sur les 7 endpoints auth) avec sécurité **opération par opération** (`OpenApiCustomizer`, `bearerAuth` sur les protégés, `"security": []` sur les publics) ; ADR-0010 et ADR-0011 ; **28 tests E4** ajoutés → `mvnw verify` **108 tests verts**. `PATCH /auth/me` → E6, A-12 → E9, HIBP → E8. | Agent |
| 2026-12-01 | E4 | **Validation utilisateur de E4.** E5 autorisé (RBAC + périmètres). | Utilisateur |
| 2026-12-01 | E5 | RBAC effectif et périmètres : ports `PermissionEvaluator`/`ScopeGuard`/`AuthorizationSnapshot`/`ZoneScope` dans `common.security`, implémentations `UserAuthorizationService` (cache TTL `app.auth.authz-cache-ttl` 30 s, borné 10 000 entrées, invalidation `invalidate()`) et `PerimeterScopeGuard` (organisation/projet/zone, couverture hiérarchique, 404 « Ressource introuvable. » identique hors périmètre/inconnu — B-12 anti-énumération) dans `identity.application` ; requête JPQL d'union des permissions (`findPermissionCodesByUserId`) ; le filtre JWT pose les permissions comme `GrantedAuthority` et refuse un jeton à `authz_version` périmé ou un compte inconnu/désactivé (401, récupération par refresh) ; refus par défaut : sans permission 403, sans périmètre 404 ; method security `@PreAuthorize` éprouvé ; **sonde de test** `AuthorizationProbeController` en `src/test` uniquement (aucun endpoint métier inventé) ; ADR-0012 ; **21 tests E5** ajoutés → `mvnw verify` **129 tests verts** (jar empaqueté) (10 enforcement MockMvc, 3 périmètres, 3 invariants RBAC, 2 `ZoneScope`, +3 filtre) ; hors lot : lecture des référentiels géographiques (§6) non livrée — à arbitrer. | Agent |
| 2026-12-01 | E5 | **Validation utilisateur de E5.** E6 ouvert (administration utilisateurs/roles/permissions/affectations). | Utilisateur |
| 2026-12-01 | E6 | Livraison lot E6 : 15 endpoints d'administration (utilisateurs, rôles, permissions, affectations) — création temporaire mot de passe serveur (B-04), PATCH profil strict (B-08), cycle de vie idempotent (B-10), rôles système protégés, replace atomique permissions (B-07), dernier admin B-10 avec audit FAILURE (REQUIRES_NEW), catalogue permissions (U-08), suppression affectation (N-08), OpenAPI N-09 (15 opérations, bearerAuth, exemples), ADR-0013 ; `mvnw verify` **176 tests** verts. | Agent |
| 2026-12-01 | E6 | **Validation utilisateur de E6.** E7 autorisé. | Utilisateur |
| 2026-12-01 | E7 | Consultation du journal d'audit : `GET /api/v1/audit` (filtres `actorId/action/entityType/outcome/from/to`, pagination, tri liste blanche `occurredAt,action,entityType,outcome`, défaut `occurredAt,desc`) et `GET /api/v1/audit/{eventId}` (404 si inconnu) ; RBAC `audit:read` ; DTO `AuditEventView` (minimisation D-05, aucun secret/PII ajouté) ; aucune écriture exposée (append-only V11 + `AuditService` MANDATORY) ; OpenAPI N-09 (résumé/params/codes/exemples, bearerAuth par défaut) ; ADR-0014. `mvnw verify` **184 tests** verts. | Agent |
| 2026-12-01 | E7 | **Validation utilisateur de E7.** E8 autorisé. | Utilisateur |
| 2026-12-01 | E8 | Démarrage E8 : inventaire endpoints/tests/OpenAPI (25 endpoints), ajout JaCoCo 0.8.14 (`prepare-agent` + `report` sur `verify`), création `docs/recette/E8_RECETTE_INVENTAIRE.md`. `mvnw verify` vert (184 tests). | Agent |
| 2026-12-02 | M4-E0 | Cadrage M4 formulaires/collecte/sync : branche `m4-formulaires-collecte-sync`, cadrage `docs/cadrage/M4_FORMULAIRES_COLLECTE_SYNC_CADRAGE.md`, ADR-0018 (proposé), SUIVI mis à jour. Aucun code métier. | Agent |
| 2026-12-02 | M4-E1..E5 | M4 formulaires/collecte/sync livré/testé : V22/V23, forms/questions/publish, submissions/workflow, sync batch idempotent, attachments/imports MVP, `CollectionIntegrationTest` 1/1 PASS Docker, recette M4. | Agent |
| 2026-12-04 | M10 | M10 gestion documentaire MVP sur `m10-gestion-documentaire` : V34/V35, domaine/repos/services/storage local abstrait, API Catalogue §11 (upload-init/content/finalize, versions, preview/download token, archive/restore, search, integrity, delete logique), RBAC/scope/confidentialité/audit, SecurityConfig permit download token. `DocumentIntegrationTest` 1/1 PASS Docker/Testcontainers ; recette `docs/recette/M10_RECETTE_INVENTAIRE.md` ; ADR-0024 accepté. | Agent |
| 2026-12-04 | M10 | Merge `m10-gestion-documentaire` -> `main` (M10-E0..E3). | Agent |
| 2026-12-04 | M11-E0 | Cadrage services transversaux Catalogue §12 p.37-38 : branche `m11-services-transversaux`, cadrage + ADR-0025 (M11-V01..V06 proposés), SUIVI mis à jour. | Agent |
| 2026-12-04 | M11 | M11 services transversaux MVP sur `m11-services-transversaux` : V36/V37, settings/risk-matrix, preferences notifications, reports/imports/exports status, compat M4 import stub, `TransversalIntegrationTest` 1/1 PASS Docker/Testcontainers, recette/ADR-0025 acceptés. | Agent |
| 2026-12-04 | M11 | Merge `m11-services-transversaux` -> `main` (M11-E0..E3). | Agent |
| 2026-12-04 | H1 | Durcissement transversal : tests négatifs RBAC 403 M10/M11 (`DocumentIntegrationTest`, `TransversalIntegrationTest`) sur `hardening-transversal`. | Agent |
| 2026-12-04 | H1 | Durcissement transversal : ajout tests négatifs scope 404 et confidentialité 403 (M10/M11) sur `hardening-transversal`. | Agent |
| 2026-12-04 | H2 | Durcissement transversal : tests négatifs RBAC/scope M8/M9 sur `hardening-transversal`. | Agent |
| 2026-12-04 | H3 | Durcissement OpenAPI N-09 M10/M11 (annotations/responses) sur `hardening-transversal`. | Agent |
| 2026-12-04 | H4 | Durcissement/residu M11: risk-matrix branchée au calcul sévérité M9 (fallback défaut) sur `hardening-transversal`. | Agent |
| 2026-12-04 | H5 | Durcissement transversal : tests négatifs RBAC 403 M1/M3/M4/M6/M7 sur `hardening-transversal`. | Agent |
| 2026-12-04 | H1-H5 | Merge `hardening-transversal` -> `main` (RBAC/scope tests, OpenAPI N-09 M10/M11, risk-matrix M9). | Agent |
| 2026-12-04 | H6 | Durcissement transversal : tests négatifs RBAC 403 M2/M5 sur `hardening-residuals`. | Agent |
| 2026-12-04 | H7 | Durcissement M11 imports : validation en-têtes CSV par type sur `hardening-residuals`. | Agent |
| 2026-12-04 | A2.1 | Ajout CRUD référentiels géographiques (POST/PATCH, reference:manage) ; compile OK, test Docker indisponible. | Agent |
| 2026-12-04 | A2.2 | Partenaires et liens projet-partenaire (A2.2) ; compile OK, test Docker indisponible. | Agent |
| 2026-12-04 | A2.4 | Cycle de vie formulaires archive/expire/reactivate/status (V39) ; compile OK. | Agent |
| 2026-12-04 | A2.3 | Activités cancel/complete, progress-method, poids, jalons (V40) ; compile OK, test Docker indisponible. | Agent |
| 2026-12-04 | A2.8 | Scission ménage, transfert membre, lignage (V41) ; compile OK, test Docker indisponible. | Agent |
| 2026-12-04 | A2.9 | CRUD éléments évaluation et recommandations transversales ; compile OK, test Docker indisponible. | Agent |
| 2026-12-04 | A2.1b | Imports géographiques CSV MVP dans M11 (validation + upsert) ; compile OK. | Agent |
| 2026-12-04 | A1.5 | Missions agent terrain MVP (V42, CRUD/statut) ; compile OK. | Agent |
| 2026-12-04 | Correctif | Fix compile A2.8/A2.4/A2.1b (imports DTO ménage, audit FormService, deps géo TransversalService) ; compile OK. | Agent |
| 2026-12-04 | A2.3 tests | Fix mapping jsonb ActivityMilestone + test intégration A2.3 (ProjectIntegrationTest) PASS. | Agent |
| 2026-12-04 | Tests annexes | Tests intégration dédiés A2.3/A2.4/A2.8/A2.9/A1.5 PASS (Docker). | Agent |
| 2026-12-04 | A2.1b tests | Endpoints imports géo exposés + test intégration TransversalIntegrationTest PASS. | Agent |
| 2026-12-04 | A2.4 sync | Conflit soumission offline sur formulaire expiré (SyncService) ; compile + CollectionIntegrationTest PASS. | Agent |
| 2026-12-04 | Baseline tests | Alignement tests invariants obsolètes (N-01/N-02) sur baseline V42/modules M1-M11 ; exécution suite complète en cours. | Agent |
| 2026-12-04 | Cloture documentaire | Ajout smoke/postman/verify + cadrage A3-A5; statut annexes résiduelles qualifié (partiel/cadré à valider). | Agent |
| 2026-12-04 | Cadrage solutions | Ajout benchmark/solutions proposees A1-A5 (OWASP/RGPD) dans docs/cadrage/solutions-cadrage-a1-a5.md; propositions a valider, non contractuelles. | Agent |
| 2026-12-04 | Qualif annexes | Ajout handler 400 MissingServletRequestPart + tests negatifs 401/400/404 sur endpoints annexes (project/beneficiary/collection/execution/transversal). | Agent |
| 2026-12-04 | A1.4 MVP | Ajout endpoints upload-status + upload-abort (M10), suppression stockage local, tests DocumentIntegrationTest existants PASS. | Agent |
| 2026-12-04 | A2.5 MVP | Workflow rapports DRAFT/IN_REVIEW/APPROVED/PUBLISHED (submit/approve/reject/publish) + V43 + TransversalIntegrationTest PASS. | Agent |
| 2026-12-04 | A2.7 partiel | Ajout endpoint POST /api/v1/auth/sessions/revoke-all (revocation sessions propres). MFA TOTP obligatoire ADMIN non implementable: module MFA/TOTP absent (P1) - a livrer avant enforcement. | Agent |
| 2026-12-04 | A1.2 MVP | Partages projet lecture seule (V44 project_shares + API CRUD + scope guard accepte partage actif) testes compile/ProjectIntegrationTest PASS. | Agent |
| 2026-12-04 | A2.6 MVP | Delegations approbation (V45 + API /api/v1/delegations mine/create/revoke, scope projet, audit). Compile OK. | Agent |
| 2026-12-04 | A2.10 MVP | Budget light (V46 permissions budget:read/manage ADMIN+FIN + budget_lines CRUD projet). Compile OK. | Agent |
| 2026-12-04 | A1.7 MVP | Workflow effacement/anonymisation (V47 erasure_requests + endpoints admin request/approve/execute, anonymisation beneficiaire/menage). Compile OK. | Agent |
| 2026-12-04 | Tests migrations | Mise a jour tests Flyway/app a V47 apres migrations V43-V47. FlywayMigrationIntegrationTest+SeBackendApplicationTests PASS. | Agent |
| 2026-12-04 | A2.7 MFA MVP | V48 user_mfa + TOTP enroll/verify/disable/status + enforcement login (code si MFA active; ADMIN bloque si mfaAdminRequired=true). Tests auth login PASS. | Agent |
| 2026-12-04 | A2.7 config | Decision "activer par defaut" notee; enforcement reste configurable (mfaAdminRequired). Activation par defaut globale differee pour eviter verrouillage bootstrap/admin sans enrôlement dans environnements existants. | Agent |
| 2026-12-04 | QA recette | Postman/smoke MVP enrichis (MFA, rapports workflow, budget, shares, delegations, erasure, upload status, revoke sessions). | Agent |
| 2026-12-04 | A1.4 reprise upload | Ajout endpoint PUT /documents/{id}/content/append (X-Upload-Offset, stockage local append) + statut upload expose uploadedBytes/expectedSizeBytes. DocumentIntegrationTest PASS. | Agent |
| 2026-12-04 | Postman auth collection | Mise a jour postman-auth-collection.json avec modules M6-M11 + annexes MVP (MFA, shares, delegations, erasure, budget, upload append/status). | Agent |
| 2026-12-05 | M0-AUDIT | Audit transversal M0 (sources + code + migrations V1-V48 + tests + OpenAPI) : 6 anomalies M0-A1..A6. Corrections : V49 seeds `project:manage` (ADMIN/DIR/COORD/CP) et `user:manage` (ADMIN) sur arbitrage utilisateur ; `ProjectShareIntegrationTest` (4) + `ErasureIntegrationTest` (7 tests nouveaux au total) ; compteurs Flyway 48→49 ; OpenAPI régénéré (252 paths) ; README/ARCHITECTURE alignés M0-M11 ; M0-A6 arbitré « conserver + documenter ». `mvnw verify` **250 tests verts** ; V49 appliquée sur base locale. Écart restant : M0-A3 (tests delegations/budget-lines). | Agent |
| 2026-12-05 | M1-AUDIT | Audit M1 projets/programmes (cadrage + ADR-0015 + recette + 56 endpoints package project) : tous protégés `@PreAuthorize`, toutes les permissions `project:*`/`budget:*` seedées (V17/V46/V49). Anomalie sécurité M1-A1 : `PartnerService` sans `ScopeGuard` sur les 4 endpoints projet-partenaire (IDOR lecture/écriture inter-organisations, 200/204 au lieu de 404) → corrigé (`requireProject` + `@AuthenticationPrincipal`). Anomalie M1-A2 : partners (8 endpoints) et budget (3) sans test → `PartnerIntegrationTest` (4) + `BudgetIntegrationTest` (4). Points ouverts documentés : M1-A5 modèle `partners` multi-org (M1-V02/A5), M1-A6 mono-test structure. `mvnw verify` **258 tests verts** ; OpenAPI régénéré (252 paths, contrat inchangé). | Agent |
| 2026-12-05 | M2-AUDIT | Audit M2 cadre logique (cadrage + ADR-0016 + recette + 18 endpoints) : 18/18 protégés, `LogframeService` sous `ScopeGuard` partout, 5 permissions `logframe:*` seedées V19 — aucune anomalie sécurité. Corrections : couverture 7 endpoints non testés + 403 isolés (create/validate/publish/export, même org) + 404 périmètre (admin étranger, 5 opérations) → `LogframeIntegrationTest` 3→6 ; note d'alignement `logframe:manage` (indicatif) dans cadrage M0 §3.3 ; recette M2 2/2→6/6 et résidu « tests négatifs/périmètre » levé. `mvnw verify` **261 tests verts**. Écarts restants : export PDF/XLSX (M2-V04), OpenAPI N-09 détaillé. | Agent |
| 2026-12-05 | M3-AUDIT | Audit M3 indicateurs (cadrage + ADR-0017 + recette + 19 endpoints) : 19/19 protégés, `IndicatorService` sous `ScopeGuard`, 9 permissions `indicator:*` seedées V21 — aucun endpoint sans droit. Anomalie sécurité M3-A1 : `GET /indicators` (sans `projectId`) et `GET /projects` (correction transverse **M1-A7**) filtraient par organisation sans tenir compte des affectations limitées à un projet (métadonnées inter-projets exposées alors que les accès directs renvoient 404 `ScopeGuard`) → `IndicatorService.list` et `ProjectService.list` filtrent sur les projets accessibles (aligné `DashboardService`/`ExecutionService`). Anomalie M3-A2 : 7 endpoints sans test, aucun 401/404 périmètre/projet → `IndicatorIntegrationTest` 2→6 et `ProjectIntegrationTest` 8→9. M3-A3 : note d'alignement `indicator:manage`/`target:manage` (indicatif → réel V21) dans cadrage M0 §3.3. M3-A4 : recette M3 1/1→6/6 et résidu « scope cross-project » levé ; recette M1 mise à jour (statut, vérifications, M1-A7). Points de conception documentés : RG-12 `DECREASE` non appliqué au taux (décision ouverte), workflow sans garde-fou d'état, `requireZone` inutilisé, stub `POST /imports/indicators` (M11), partages M0 absents de la liste. Contrat OpenAPI inchangé (régénération non requise), aucune migration. `mvnw verify` **266 tests verts**. | Agent |
| 2026-12-05 | M4-AUDIT | Audit M4 formulaires/collecte/sync (cadrage + ADR-0018 + recette + 32 endpoints) : 32/32 protégés, 16 permissions `form:*`/`submission:*`/`sync:*`/`attachment:upload`/`import:collections` seedées V23 — aucun endpoint sans droit. **5 anomalies de sécurité corrigées** : M4-A1 fuite multi-tenant critique (`GET /forms` + `GET /submissions` sans `projectId` = toutes organisations, filtre `formId` sans périmètre) → filtrage par projets accessibles + 404 masqué (`FormService.list`, `SubmissionService.list`) ; M4-A2 oracle de création (`findByClientUuid` avant `requireProject` → 409 inter-tenant) → périmètre d'abord, doublon étranger 404 masqué, même projet 409 (`SubmissionService.create`) ; M4-A3 fuite `serverId` + empoisonnement receipts (DUPLICATE avant `requireProject`) → scope d'abord sans écriture hors périmètre, CONFLICT sans `serverId` pour un doublon étranger (`SyncService.processItem`) ; M4-A4 IDOR `GET /sync/status` (aucun contrôle de propriétaire sur `deviceId`) → filtrage par périmètre avec **migration V50** `sync_receipts.project_id` (backfill, FK, index ; V22/V23 inchangées), device hors périmètre = liste vide anti-oracle (`SyncService.status`) ; M4-A5 IDOR attachments (`chunks`/`complete` sans propriétaire) → `createdBy == principal`, 404 masqué (`AttachmentController`). M4-A6 : 17/32 endpoints sans test, aucun 401/403 isolé/404 périmètre → `CollectionIntegrationTest` 4→13. M4-A7 : note d'alignement `form:manage`/`submission:validate_n1/n2` (indicatif → réel V23) dans cadrage M0 §3.3. M4-A8 : compteurs Flyway V49→V50 (`FlywayMigrationIntegrationTest`, `SeBackendApplicationTests`). Résidus documentés : BF-M4-06, `@Valid` absent sur reject/corrections, lat/lon sans bornes, `REJETEE` terminal, N1 sans contrôle créateur≠validateur, `reactivate`+`expiresAt`, verrou `clientUuid` par receipt `REJECTED`, stub imports 400, ADR-0018 « Proposé ». Contrat OpenAPI inchangé (régénération non requise). `mvnw verify` **275 tests verts**. | Agent |
| 2026-12-05 | M0-FINAL | Finalisation du socle : **révocation immédiate** des access tokens (contrôle `sid` owner/non révoquée/non expirée à chaque requête, sans cache ; logout exempté pour rester idempotent) ; **A-12** (`GET /auth/sessions` sans secret, `DELETE /auth/sessions/{id}` avec 404 anti-IDOR, `POST /auth/sessions/revoke-others`, `revoke-all` sous `session:revoke_own`) ; **MFA durcie** (`mfa:manage_own` sur les 4 endpoints, rate limit 5/5 min, audits d'échec) ; **V51** retire 7 permissions de lecture à ADMIN (B-09 : `beneficiary:read`/`read_nominative`, `household:read`/`read_nominative`, `document:read`/`read_sensitive`/`download`), écritures et `project:*` conservés sous arbitrage ; correctif latent M2 `deleteResult` (suppression explicite des hypothèses, alignée `ON DELETE CASCADE`) ; tests `M0SocleSecurityIntegrationTest` (12) + `MfaSecurityIntegrationTest` (2) + `JwtAuthenticationFilterTest` (+2), ADMIN→ADMIN+SE sur bénéficiaires/documents, Flyway V50→V51 ; ADR-0026 (proposé), matrice/recette E8 refondues, cadrage M0 §13. `mvnw.cmd -B verify` **291 tests verts**, BUILD SUCCESS. | Agent |
| 2026-12-05 | M0-ARBITRAGES | Application des 8 arbitrages de finalisation (V52 `V52__module0_arbitrations_scope.sql`) : **ADMIN strictement technique** (whitelist 34 permissions, `project:read_metadata` seul accès projet, aucune écriture métier) ; **masquage M8-V01** backend (`***` sans `read_nominative`, détails/listes) ; **audit par organisation** (`audit:read_all` ADMIN global, `audit:read` DIR filtré, `audit_events.organization_id` + backfill + index, événements immuables) ; **`must_change_password`** bloquant 403 `PASSWORD_CHANGE_REQUIRED` (change-password/logout/me autorisés, flag remis à `false`) ; **secrets** (`DB_PASSWORD` sans défaut, `ProductionSecretValidator`, TOTP chiffré AES-GCM avec clé hors base, 8 codes de secours hachés à usage unique) ; **BAIL** `reference:read` seul ; **délégations P1** désactivées → 501. Tests : `Module0ArbitrationsIntegrationTest` (9) + `RbacSeedInvariantsTest` réécrit + tests métier migrés ADMIN→utilisateur opérationnel ; Flyway V51→**V52** ; ADR-0026 §5–§9 + arbitrages résolus, matrice/recette E8 et cadrage M0 §13 alignés. `mvnw.cmd -B verify` **301 tests verts**, BUILD SUCCESS. | Agent |
| 2026-12-05 | M1-E5 | Finalisation M1 Projets et programmes (migration additive **V53** `V53__finalize_m1_projects_donors_partners.sql`, sans réécrire V15/V16/V17/V38/V40/V46) : **bailleurs** `Donor` enrichis + `DonorService`/`/api/v1/donors` (CRUD, `DonorType`, unicité code/org, archivage/restauration, blocage si projets non clôturés, scoping, audit) ; **partenaires** `Partner` typés (`IMPLEMENTATION`/`INSTITUTIONAL`/`OTHER`) + `organization_id`, CRUD paginé `/api/v1/partners`, unicité et archivage, liens projet conservés ; **projet** `general_objective`, `beneficiaries_target`, `created_by`, `started_at`, fiche modifiable seulement en `EN_PREPARATION`, soumission RG-03 renforcée (devise, objectif général, objectif, zone, budget, dates, bailleur) ; **workflow** `/start` (`APPROUVE`→`EN_COURS`), `/return` et `/reject` (`SOUMIS`→`EN_PREPARATION`, motif obligatoire, historique distinct), permissions V53 `project:start/return/reject` ; **zones** multi-niveaux région→département→commune→village (niveau le plus profond, chaîne d'ancêtres contrôlée, déduplication, filtres liste par niveau) ; **affectations** limitées à l'organisation du projet et aux zones du projet ; **documents** `GET /projects/{id}/documents` ; correction statut activité `ACHEVEE`. Tests : `DonorIntegrationTest` (3), `PartnerIntegrationTest` 4→7, `ProjectIntegrationTest` 9→13, `ProjectStructureIntegrationTest` 1→5 ; Flyway V52→**V53** ; cadrage M1, recette M1 et ce suivi alignés. `mvnw.cmd -B verify` **315 tests verts**, BUILD SUCCESS. | Agent |
| 2026-12-06 | M2-FINAL | Finalisation M2 Cadre logique et théorie du changement (migration additive **V54** `V54__finalize_m2_logframe_theory_workflow.sql`, sans réécrire V18/V19) : **théorie du changement** (`problem_statement`, `causes`, `expected_changes`, `result_chain`, `external_conditions`) ; **workflow** `DRAFT`→`SUBMITTED`→`VALIDATED`→`PUBLISHED` + `submit`/`validate`/`return`/`reject`/`publish`, séparation soumissionnaire/validateur, immutabilité publiée ; **résultats** enrichis (responsable, période, statut `PLANIFIE/EN_COURS/ATTEINT/ABANDONNE`, sources de vérification, ordre, parent) ; **hypothèses typées** `HYPOTHESIS`/`EXTERNAL_CONDITION` ; **liens objectifs M1** (`logframe_result_objectives`, FK dure) ; **historique append-only** (`logframe_history`) ; **versionnement par copie** depuis une version publiée ; **API** submit/validate/return/reject/publish/versions/history/theory-of-change, GET résultat, désassociations ; permissions `logframe:submit` + `logframe:validate` DIR/COORD. Contrôles : 1 IMPACT, chaîne complète, ≥1 PRODUIT par EFFET, ≥1 indicateur + sources par PRODUIT, ≥1 hypothèse/condition externe, code unique, dates cohérentes avant mutation, périmètre projet/organisation. Tests : `LogframeIntegrationTest` **10/10 PASS** ; `mvnw -B verify` **319 tests verts**, BUILD SUCCESS ; correctif `updateResult` (validation avant mutation pour éviter un flush invalide → 500). Flyway V53→**V54** ; OpenAPI régénéré (**277 paths, 409 schémas**) ; cadrage M2, ADR-0016, recette M2 et ce suivi alignés. Écarts assumés : export PDF/XLSX stub, liens M3/M9 sans FK dure. | Agent |
| 2026-12-06 | M3-FINAL | Finalisation M3 Indicateurs, cibles et réalisations (migration additive **V55** `V55__finalize_m3_indicators_targets_realisations.sql`, sans réécrire V20/V21) : **indicateur** enrichi (`indicator_type`, `means_of_verification`, `manager_id`, statut `ACTIVE/INACTIVE/ARCHIVED`, `baseline_date`, `calculation_version`) ; **cibles** désagrégées (`disaggregation_id`/`disaggregation_value`) et multi-périodes sans écrasement, chevauchement même granularité+désagrégation 409 ; **réalisations** avec `justification`, désagrégation et traçabilité de workflow ; **workflow** `SUBMITTED→VALIDATED/REJECTED` uniquement, séparation déclarant/validateur RG-21 (409), correction hors `VALIDATED` remettant en `SUBMITTED`, `VALIDATED` immuable (409) ; **calculs** directionnels `INCREASE = réalisé/cible×100`, `DECREASE = cible/réalisé×100`, cible nulle/absente `N/A`, progression depuis baseline, garde-fous division par zéro, agrégations `SUM/AVERAGE/LAST/COUNT/MIN/MAX_VALIDATED`, agrégat multi-indicateurs refusé si projet/unité/sens/méthode différents ; **désagrégations** create/update/delete protégé (409 si utilisée) ; **historique** append-only `indicator_history` ; **API** catalogue filtré (`type`/`status`/`managerId`), statistiques par indicateur et agrégat, `GET /indicators/{id}/results`, `PATCH /realisations/{id}`, `PATCH/DELETE` désagrégations ; permissions `indicator:validate_realisation` étendues CP/COORD/DIR. Tests : `IndicatorIntegrationTest` **15/15 PASS** (cycle de vie, DECREASE, zéro/N/A, valeurs nulles, cibles multiples, chevauchements, rejet/correction, immutabilité, désagrégations, statistiques, agrégats, RBAC/scope) ; `mvnw -B verify` **328 tests verts**, BUILD SUCCESS ; Flyway V54→**V55** ; OpenAPI régénéré (**281 paths, 418 schémas**) ; cadrage M3, ADR-0017, recette M3 et ce suivi alignés. Écarts assumés : export CSV/XLSX/PDF 400 explicite, stub imports M11, `zoneLabel` libre, partages M0 absents de la liste. | Agent |
| 2026-12-06 | M4-FINAL | Finalisation M4 formulaires/collecte/sync (migration additive **V56** `V56__finalize_m4_collection_sync_attachments_imports.sql`, sans réécrire V22/V23/V36/V50) : **collecte terrain** (`assigned_to`, `zone_id`, `collection_date`, `respondent_type`, `respondent_ref`, `beneficiary_id`, bornes GPS, cohérence projet/organisation) ; **validation serveur BF-M4-06** (`SubmissionValidator` : types, obligatoires, options, GPS, fichiers, `showIf`/`visibleIf`, rejouée création/soumission/sync) ; **synchronisation** (`sync_devices` propriétaire unique, refus global d'un appareil d'autrui, `sync_receipts.owner_id`, `GET /sync/status` propriétaire + périmètre, rejets non persistés pour reprise) ; **pièces jointes réelles** (M10 `ObjectStorageService`, multipart/fragments, 1 Mo/20 Mo, SHA-256 serveur, type MIME/extension, assemblage, finalisation, download sécurisé, suppression, nettoyage planifié) ; **import CSV/XLSX/XLS réel** (Apache POI + commons-csv, colonnes/alias, validation métier, erreurs par ligne, doublons, idempotence SHA-256 + formulaire + créateur, `collection_import_jobs`, traitement partiel `REQUIRES_NEW`) ; **RBAC** `attachment:read` pour rôles opérationnels (ADMIN reste technique) ; conflits M11 évités (`collection_import_jobs`, `GET /imports/collections/{jobId}`). Tests : `CollectionIntegrationTest` **19/19 PASS** (upload réel, mauvais type/taille/hash, doublon, sync répétée, conflit, mauvais propriétaire, autre organisation, version incompatible, imports CSV/XLSX, reprise) ; `mvnw.cmd -B verify` **334 tests verts**, BUILD SUCCESS ; Flyway V55→**V56** ; ADR-0018 **Accepté**, cadrage/recette/SUIVI alignés. Écarts assumés : antivirus non intégré, PWA/IndexedDB et notifications hors backend, import partiel par conception. OpenAPI régénéré (**286 paths, 423 schémas**). | Agent |
| 2026-12-06 | M5-FINAL | Finalisation M5 Suivi de l'exécution et actions correctives (migration additive **V57** `V57__finalize_m5_execution_actions_correctives.sql`, sans réécrire V24/V25) : **suivi activités** (zone, dates réelles, justificatifs, blocage, responsable, quantités planifiée/validée) ; **avancement** workflow `DRAFT→SUBMITTED→VALIDATED/REJECTED`, rejet motivé, version corrective, calcul quantité validée/planifiée, agrégation pondérée, `ACHEVEE` automatique et réouverture ; **écarts/retards** (`/activities/overdue`, variance) ; **actions correctives** (cause, responsable, échéance, priorité, avancement, preuves, vérification, clôture/annulation, historique typé, liens activité/projet/risque/recommandation) ; **missions terrain** (zone, équipe, programme, constats, preuves, dates réelles, workflow `PLANNED→IN_PROGRESS→DONE→VALIDATED`/`CANCELLED`, validation) ; **RBAC** `field_mission:*` + `corrective_action:verify` (V57, jamais ADMIN). Tests : `ExecutionIntegrationTest` **16/16 PASS** ; `mvnw.cmd -B verify` **340 tests verts**, BUILD SUCCESS ; Flyway V56→**V57** ; OpenAPI régénéré (**291 paths, 432 schémas**) ; ADR-0019 **Accepté**, cadrage/recette/SUIVI alignés. Écarts assumés : pondération par unité non implémentée, références M7/M9/M10 souples, export/tableau de bord M5 hors périmètre. | Agent |
| 2026-12-06 | M6-FINAL | Finalisation M6 Tableaux de bord et analyses (migrations additives **V58** `V58__finalize_m6_dashboards_analytics.sql` + **V59** `V59__complete_m6_dashboard_role_mappings.sql`, sans réécrire V26/V27) : **agrégats réels** M1/M3/M5/M7/M8/M9 (projets/statuts/zones, activité/avancement/retards/blocages/actions correctives, indicateurs recalculés, bénéficiaires/ménages/interventions, risques/criticité/mitigations, évaluations/recommandations) ; **budget** prévu/engagé/dépensé/disponible/taux par devise avec `NOT_AVAILABLE` ciblé ; **vues** `overview/portfolio/project/indicators/activities/beneficiaries/risks/evaluations/geography/zones/periods/series/breakdown/filters/me/budget/trends` ; **profils** DIRECTION/COORDINATION/CHEF_PROJET/SUIVI_EVALUATION/FINANCE/SUPERVISION/AGENT/ADMINISTRATION/BAIL/LECTEUR ; **périmètre** projet>village>commune>département>région>organisation + partages actifs ; **RBAC** V58 (`dashboard:overview:read`, `dashboard:filter:read`, `dashboard:evaluation:read`, `dashboard:profile:read`, jamais ADMIN) + V59 (complément des profils opérationnels) ; **exports** CSV/JSON par `section` avec contrôle de la permission de section. Tests : `DashboardIntegrationTest` **9/9 PASS**, `RbacSeedInvariantsTest` **4/4 PASS** ; `mvnw.cmd -B verify` **347 tests verts**, BUILD SUCCESS ; Flyway V57→**V58**→**V59** ; OpenAPI régénéré (**299 paths, 447 schémas**) ; ADR-0020 **Accepté**, cadrage/recette/SUIVI alignés. Écarts assumés : financement obtenu non modélisé, PDF/XLSX hors scope, pas de snapshot/cache. | Agent |
| 2026-12-06 | M8-FINAL | Finalisation M8 Bénéficiaires, ménages et interventions (migrations additives **V62** `V62__finalize_m8_beneficiaries_households_interventions.sql` + **V63** `V63__complete_m8_beneficiary_permissions.sql`, sans réécrire V30/V31) : **individus** (statut `ACTIVE/INACTIVE/MERGED`, âge de repli, vulnérabilité encadrée, fusion `merged_into_id`, recherche, chronologie, historique) ; **ménages** (chef relié à un individu, statut `ACTIVE/INACTIVE/DISSOLVED`, membres actifs, relations encadrées, scission/transfert avec lignage) ; **inscriptions projet** (multi-projets, type, catégorie, zone, statut `ACTIVE/EXITED/MERGED`, dates d’entrée/sortie) ; **interventions** (zone, responsable, workflow `DRAFT -> SUBMITTED -> VALIDATED` + `REJECTED` motivé, horodatages, justificatifs UUID) ; **doublons** (score heuristique nom/date/âge/sexe/téléphone/pièce/village, seuils 30/40, cas persistés, signalement manuel, résolution `KEEP_SEPARATE`/`MERGE`, fusion non destructive) ; **historique append-only** `beneficiary_history` (5 types de sujets, triggers anti-`UPDATE`/`DELETE`) ; **comptages uniques** par `DISTINCT` sur inscriptions actives + interventions validées + membres de ménages, règles documentées, exclusion des `MERGED` ; **confidentialité** masquage backend `***`/null sans `read_nominative`/`read_sensitive`, audit des consultations sensibles, exports CSV masqués/plafonnés à 5 000 lignes/audités, restrictions interprojets/interorganisations ; **RBAC V63** 12 permissions complémentaires et mappings DIR/COORD/CP/SE/SUP/AGENT, ADMIN exclu. Tests : `BeneficiaryIntegrationTest` **7/7 PASS** (cycle complet/comptage, doublons+fusion, signalement/fusion directe, workflow, permissions/périmètre/masquage, exports, scission/transfert) ; `mvnw.cmd -B verify` **BUILD SUCCESS, 354 tests verts** ; Flyway V61→**V63** ; OpenAPI régénéré (**329 paths, 484 schémas**) ; cadrage M8, ADR-0022, recette M8 et ce suivi alignés. Écarts assumés : matching heuristique sans ML/biométrie, chiffrement applicatif champ à champ hors scope, preuves UUID souples M10, notifications/PDF/XLSX hors périmètre. | Agent |


---

## Retours d'integration du front BINOV — branche `binov/retours-integration` (2026-12-11)

Corrections issues de `suivie_front/docs/integration/BACKEND_TOPO.md` (B31 a B54).
Statut : `LIVRE` — compile (`mvnw compile` et `test-compile`), demarrage reel verifie
(V69 a V77 appliquees, `ddl-auto=validate`, health UP). Tests d'integration **non lances**
(Docker absent) : certains tests existants attendent l'ancien comportement (publication de
rapport sans approbation, login MFA en INVALID_CREDENTIALS) et devront etre ajustes.

| Commit | Objet |
|---|---|
| `b4cecd1` | B53 regression M3 (nature d'indicateur) |
| `75c4417` | B46-B49 rapports (ReportDataBuilder, perimetre, revue) |
| `9e7e120` | B33, B34, B38, B40, B45 (separation des taches, EvidenceGuard) |
| `045a192` | B36, B37, B41, B42, B44 (V76) |
| `830aa4e` | B31, B32, B39, B50 |
| `4efa271` | B35 (V77), B51, B52, B54 |

| (B43) | Connecteurs KoboToolbox / ODK Central (V78) |

### B43 — connecteurs KoboToolbox / ODK Central (V78)
- Table `collection_connectors` ; secret (jeton Kobo, mot de passe ODK) chiffre par `SecretCipher`,
  jamais renvoye (`hasSecret`).
- API : `GET|POST /projects/{id}/connectors`, `GET|PATCH|DELETE /connectors/{id}`,
  `GET /connectors/{id}/source-fields` (test + champs), `POST /connectors/{id}/sync`.
  Droits : `import:read` (lecture), `import:collections` (gestion, synchronisation).
- Synchronisation : soumissions posterieures au curseur (date de soumission), 2000 au plus par
  passage, `clientUuid` = UUID source (ou derive) pour le dedoublonnage, une transaction par
  soumission, collectes creees soumises au nom de l'auteur du connecteur.
- Periodique : `ConnectorScheduler`, `app.connectors.sync-interval-ms` (30 min), seulement si
  l'auteur a encore `import:collections` sur le projet.
- Securite reseau (`ConnectorHttp`) : HTTPS et adresse publique obligatoires, pas de redirection,
  pagination limitee a l'hote, reponse plafonnee a 30 Mo ; assouplissements
  `app.connectors.allow-http` et `app.connectors.allow-private-hosts` (serveur ODK interne).
- Non teste contre un vrai serveur Kobo / ODK (pas d'acces depuis l'environnement de dev).

Hors lot : module M11 selon `M11_SPEC_BACKEND.md`.


## M11 Gestion financiere — lot 1 « socle comptable » (V79, 2026-12-11)

Specification : `suivie_front/docs/cadrage/M11_SPEC_BACKEND.md` (sections 2, 3.1, 3.6, 11).
Statut : `LIVRE` — compile ; V79 appliquee et validee (`ddl-auto=validate`) ; declencheurs R5
verifies en base (modification, modification de ligne et suppression d'une ecriture POSTED
refusees). Scenario HTTP de bout en bout execute sur le backend local le 2026-12-11 :
14/14 controles OK (comptable sans droit de validation, numero attribue, R5 modification et
suppression refusees, R6 422, extourne et numerotation continue, double extourne refusee,
balance equilibree, grand livre solde, cloture de novembre, R7 409). Comptes de test
`compta.test@binov.local` et `fin.test@binov.local` en base locale. Tests d'integration
JUnit non ecrits (consigne utilisateur).

- Role `COMPTA` ; droits `finance:read`, `finance:settings`, `journal:write`,
  `journal:approve`, `period:close` (repartition de la specification, section 2).
- Tables `fin_accounts`, `fin_journals`, `fin_fiscal_periods`, `fin_journal_entries`,
  `fin_journal_lines` (prefixe `fin_` : distinctes de la chaine V72, hors cadrage).
- R5 : numero continu par journal attribue a la validation sous verrou pessimiste ; aucune
  modification ni suppression d'une ecriture validee (API + declencheurs) ; extourne.
- R6 : debit = credit et non nul avant validation (422 `UNBALANCED_ENTRY`).
- R7 : periode creee ouverte a la premiere ecriture ; cloture dans l'ordre, sans brouillon
  restant ; aucune ecriture dans une periode cloturee (409 `PERIOD_CLOSED`).
- R3 applique aux ecritures manuelles : l'auteur ne valide pas sa propre ecriture.
- R9 : une devise par ecriture ; grand livre et balance ventiles par devise.
- Plan de comptes par defaut (SYCEBNL, base SYSCOHADA) et journaux ACH, BQ1, CA1, OD,
  installes par `POST /finance/accounts/initialize` : **a valider par l'expert-comptable**.
- Hors lot : licence M11 (`MODULE_NOT_LICENSED`, pas de gestion de licence au backend),
  lien des journaux BANK/CASH aux comptes de tresorerie (lot 3).


## M11 Gestion financiere — lot 2 « chaine de la depense » (V80, 2026-12-11)

Statut : `LIVRE` — compile ; V80 appliquee ; scenario de bout en bout execute le 2026-12-11 sur
le backend local : **67/67 controles OK** (script `scratchpad/m11/lot2_check.py`) : projet et
lignes budgetaires, bon de commande complet (engagement, visa, validation COORD, service fait,
ecart de facture refuse, liquidation, ordre, paiement), petite depense (plafond, reliquat),
avance (blocage d'une seconde avance, justification, solde), demande d'un coordinateur
validee par le directeur, rejet motive, balance equilibree, 401 et 421 soldes, banque
24 500 000, caisse 190 000, execution budgetaire par ligne. Comptes de test CP, COORD, DIR,
COMPTA, FIN en base locale. R4 (ordonnateur ayant aussi le droit d'executer) verifie par le
code, pas en conditions reelles (aucun compte de test ne cumule les deux droits). Tests JUnit
non ecrits (consigne).

- Droits du lot 2 (specification section 2) et repartition par role.
- Tables `fin_settings`, `fin_sequences`, `fin_suppliers`, `fin_expenses`, `fin_purchase_orders`,
  `fin_deliveries`, `fin_invoices`, `fin_payments`, `fin_justifications`, `fin_expense_events`
  (trace immuable, declencheur) ; `budget_lines.account_id`.
- Circuits PURCHASE_ORDER, PETTY, ADVANCE avec leurs etats (specification 4.1 a 4.3).
- `ExpenseRules` : une seule source pour refuser une action et calculer `availableActions`
  (critere 11). R1 validation avant tout decaissement ; R2 DIR seulement pour une demande de
  coordinateur ; R3 le demandeur ne traite pas sa demande, le valideur ne paie ni ne decaisse ;
  R4 l'ordonnateur n'execute pas (403 `PAYMENT_SEPARATION_REQUIRED`) ; R8 pas de paiement sans
  service fait ni facture ; R10 rejet motive (5 caracteres), engagement libere, facture
  liquidee extournee ; R11 trace de chaque etape.
- Controles : devis (1 au moins, 3 au-dela de 3 000 000), plafond petite depense (422),
  fractionnement (alerte), avance non soldee (409), disponible de la ligne (409), ecart
  facture / bon (409 au-dela de 5 %), tresorerie suffisante, pieces + reliquat = decaisse.
- Ecritures generees et validees dans la transaction de l'etape : liquidation (ACH),
  paiement (BQ1/CA1), petite depense, avance (421), justification (OD), reliquat.
- Disponible calcule a la demande (`BudgetAvailability`) ;
  `GET /projects/{id}/budget-execution`.
- Parametres (`/finance/settings`) et fournisseurs (`/finance/suppliers`).
- Ecarts assumes pour ce lot : tresorerie par comptes 521/571 et journaux BQ1/CA1 (comptes
  de tresorerie au lot 3) ; preuve de paiement facultative ; validation des petites depenses
  une par une (mode « etat de caisse » non livre).

## M11 Gestion financiere — lots 3 a 5 « tresorerie, bailleurs, cloture » (V83-V85, 2026-12-11)

Statut : `LIVRE` — compile ; V83 a V85 appliquees ; scenario execute le 2026-12-11 :
**58/58 controles OK** (`scratchpad/m11/lot345_check.py`) sur la base locale, et cloture
annuelle **14/14 OK** (`lot5_closing_check.py`) sur une copie de la base (`se_lot5`, supprimee
ensuite) pour ne pas verrouiller 2026. Tests JUnit non ecrits (consigne).

- Lot 3 (V83) : `fin_treasury_accounts` (sous-compte 521x/571x et journal BQn/CAn par compte),
  virements internes `fin_cash_transfers` (COMPTA prepare, FIN valide, deux ecritures via 585,
  solde verifie a la validation, rejet motive), arretes de caisse `fin_cash_counts` (ecart
  explique, valideur distinct), rapprochements `fin_bank_reconciliations` (ecart nul, valideur
  distinct, ligne pointee une seule fois). Paiement et decaissement depuis un compte choisi
  (`treasuryAccountId`, meme devise, caisse pour les especes). IBAN conserve masque.
- Lot 4 (V84) : conventions `fin_donor_agreements` et tranches `fin_donor_tranches`
  (`budget:revise`), reception D 52x / C 458 (`cash:manage`), situation des fonds (recu,
  justifie hors dotations, solde, tresorerie du projet, coherence), rapport financier par ligne
  budgetaire (`donor_report:read`).
- Lot 5 (V85) : immobilisations `fin_assets`, dotations lineaires au prorata (D 681 / C 28x,
  une fois par an), cloture annuelle `fin_fiscal_years` (`period:close` : aucun mois de janvier
  a novembre ouvert, aucun brouillon, resultat vers 130 par devise, decembre clos), bilan et
  compte de resultat simplifies, export CSV `;` des ecritures.
- Choix : pas d'ecriture d'a-nouveaux (la balance et le grand livre recalculent l'ouverture sur
  tout l'historique) ; un mois jamais ouvert anterieur a un mois clos est refuse
  (`FiscalPeriodRepository.existsClosedAfter`).
- A valider par l'expert-comptable : comptes 458 et 585, presentation des etats, gabarit
  TOM²PRO.
