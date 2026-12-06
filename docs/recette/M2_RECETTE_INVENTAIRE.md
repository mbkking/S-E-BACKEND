<!-- Document M2_RECETTE_INVENTAIRE.md : inventaire et statut de recette du Module 2 Cadre logique. -->
# M2 — Recette et inventaire (Cadre logique et théorie du changement)

## 1. Statut
- **Statut** : FINALISÉ (V54, 2026-12-06).
- **Branche** : `m2-cadre-logique-theorie-du-changement`
- **Date** : 2026-12-06
- **Preuve principale** : `LogframeIntegrationTest` **10/10 PASS** sous Docker/Testcontainers (2026-12-06).

## 2. Endpoints livrés
| Méthode | Endpoint | Droit | Statut |
|---|---|---|---|
| GET | /api/v1/projects/{projectId}/logframes | logframe:read | Livré |
| POST | /api/v1/projects/{projectId}/logframes | logframe:create | Livré |
| GET | /api/v1/logframes/{logframeId} | logframe:read | Livré |
| PATCH | /api/v1/logframes/{logframeId} | logframe:update | Livré |
| POST | /api/v1/logframes/{logframeId}/results | logframe:update | Livré |
| GET | /api/v1/results/{resultId} | logframe:read | Livré |
| PATCH | /api/v1/results/{resultId} | logframe:update | Livré |
| DELETE | /api/v1/results/{resultId} | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/activities | logframe:update | Livré |
| DELETE | /api/v1/results/{resultId}/activities/{activityId} | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/objectives | logframe:update | Livré |
| DELETE | /api/v1/results/{resultId}/objectives/{objectiveId} | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/indicators | logframe:update | Livré |
| DELETE | /api/v1/results/{resultId}/indicators/{indicatorId} | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/risks | logframe:update | Livré |
| DELETE | /api/v1/results/{resultId}/risks/{riskId} | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/assumptions | logframe:update | Livré |
| GET | /api/v1/results/{resultId}/assumptions | logframe:read | Livré |
| DELETE | /api/v1/results/{resultId}/assumptions/{assumptionId} | logframe:update | Livré |
| PATCH | /api/v1/assumptions/{id} | logframe:update | Livré |
| DELETE | /api/v1/assumptions/{id} | logframe:update | Livré |
| GET | /api/v1/logframes/{logframeId}/diagram | logframe:read | Livré |
| GET | /api/v1/logframes/{logframeId}/theory-of-change | logframe:read | Livré |
| POST | /api/v1/logframes/{logframeId}/submit | logframe:submit | Livré |
| POST | /api/v1/logframes/{logframeId}/validate | logframe:validate | Livré |
| POST | /api/v1/logframes/{logframeId}/return | logframe:validate | Livré |
| POST | /api/v1/logframes/{logframeId}/reject | logframe:validate | Livré |
| POST | /api/v1/logframes/{logframeId}/publish | logframe:publish | Livré |
| POST | /api/v1/logframes/{logframeId}/versions | logframe:create | Livré |
| GET | /api/v1/logframes/{logframeId}/versions | logframe:read | Livré |
| GET | /api/v1/logframes/{logframeId}/history | logframe:read | Livré |
| GET | /api/v1/logframes/{logframeId}/export | logframe:read | Livré (json ; pdf/xlsx stub 400) |

## 3. Vérifications
- `mvnw -DskipTests compile` : BUILD SUCCESS.
- `mvnw -B verify` : **BUILD SUCCESS**, **319 tests verts**, 0 échec (2026-12-06, Docker Desktop actif).
- `mvnw -Dtest=LogframeIntegrationTest test` : **10/10 PASS** (2026-12-06) :
  - cycle complet : théorie du changement, chaîne IMPACT → EFFET → PRODUIT, responsable/période/statut, objectifs, hypothèses, soumission, séparation des tâches, validation, publication, immutabilité ;
  - versionnement par copie depuis une version publiée, conservation des résultats/liens/hypothèses, consultation des versions ;
  - historique append-only et endpoints théorie du changement / diagramme ;
  - chaîne incomplète, impact multiple, doublon de code, produit rattaché à un impact, produit sans indicateur/sources, hypothèse manquante ;
  - dates incohérentes, hypothèse en doublon, changement de niveau incompatible, auto-parenté, suppression d’un parent avec enfants ;
  - références hors projet (activité, objectif, parent), responsable hors organisation ;
  - associations/désassociations activités, indicateurs, risques, objectifs, hypothèses ;
  - retour/rejet motivés et traçabilité ;
  - export PDF stub 400 et export JSON 200 ;
  - RBAC : 403 sans permission, 401 sans jeton, 404 hors périmètre projet.
- Migration V54 appliquée par Flyway sur PostgreSQL (schéma validé par Hibernate `ddl-auto=validate`).

## 4. Résidus
- Export PDF/XLSX réel (M2-V04) non implémenté ; `format=json` opérationnel.
- Liens indicateurs/risques sans FK dure tant que M3/M9 n’exigent pas le contraire (M2-V02/V03) ; les identifiants sont conservés et restitués.
- `mvnw verify` complet exige Docker Desktop pour les tests Testcontainers ; il a été exécuté avec Docker actif le 2026-12-06 (319 tests verts).
