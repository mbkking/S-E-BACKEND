<!-- Document M2_RECETTE_INVENTAIRE.md : inventaire et statut de recette du Module 2 Cadre logique. -->
# M2 — Recette et inventaire (Cadre logique et théorie du changement)

## 1. Statut
- **Statut** : TESTÉ (tests intégration ciblés PASS sous Docker).
- **Branche** : `m2-cadre-logique-theorie-du-changement`
- **Date** : 2026-12-02

## 2. Endpoints livrés
| Méthode | Endpoint | Droit | Statut |
|---|---|---|---|
| GET | /api/v1/projects/{projectId}/logframes | logframe:read | Livré |
| POST | /api/v1/projects/{projectId}/logframes | logframe:create | Livré |
| GET | /api/v1/logframes/{logframeId} | logframe:read | Livré |
| PATCH | /api/v1/logframes/{logframeId} | logframe:update | Livré |
| POST | /api/v1/logframes/{logframeId}/results | logframe:update | Livré |
| PATCH | /api/v1/results/{resultId} | logframe:update | Livré |
| DELETE | /api/v1/results/{resultId} | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/activities | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/indicators | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/assumptions | logframe:update | Livré |
| GET | /api/v1/results/{resultId}/assumptions | logframe:read | Livré |
| PATCH | /api/v1/assumptions/{id} | logframe:update | Livré |
| POST | /api/v1/results/{resultId}/risks | logframe:update | Livré |
| GET | /api/v1/logframes/{logframeId}/diagram | logframe:read | Livré |
| POST | /api/v1/logframes/{logframeId}/validate | logframe:validate | Livré |
| POST | /api/v1/logframes/{logframeId}/publish | logframe:publish | Livré |
| GET | /api/v1/logframes/{logframeId}/versions | logframe:read | Livré |
| GET | /api/v1/logframes/{logframeId}/export | logframe:read | Livré (json; pdf/xlsx stub 400) |

## 3. Vérifications
- `mvnw -DskipTests compile` : BUILD SUCCESS.
- `mvnw -Dtest=LogframeIntegrationTest test` : **6/6 PASS** (2026-12-05, audit M2) : lifecycle (création, résultats, hypothèses, liens activités, diagram, validate, publish, immutabilité publié, versions), stub export pdf 400 + validate sans résultat 400, 403 sans `logframe:read`, **403 create/validate/publish/export sans permission (même organisation, isolé du 404)**, **404 périmètre projet (admin d'une autre organisation sur les 5 opérations testées)**, couverture nominale 200 des endpoints précédemment non testés (GET list, GET détail, PATCH/DELETE résultat, liens indicateurs/risqs, GET/PATCH hypothèses, export `format=json`).

## 4. Résidus
- Export PDF/XLSX réel (M2-V04) non implémenté.
- ~~Tests négatifs/périmètre à compléter~~ — **levé le 2026-12-05** (audit M2).
- OpenAPI N-09 détaillé.
- Liens indicateurs/risques sans FK dure tant que M3/M9 absents (M2-V02/V03).
