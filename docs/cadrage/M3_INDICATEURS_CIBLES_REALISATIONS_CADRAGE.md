<!-- Document M3_INDICATEURS_CIBLES_REALISATIONS_CADRAGE.md : cadrage du Module 3 Indicateurs, cibles et realisations. -->
# Cadrage — Module 3 (M3) Indicateurs, cibles et réalisations

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M3 — Indicateurs, cibles et réalisations |
| Branche | `m3-indicateurs-cibles-realisations` |
| Statut | EN_COURS (E0 cadrage) |
| Date | 2026-12-02 |
| Sources | `Catalogue_API.pdf` §4 p.14-16 ; `Cahier_des_charges.pdf` BF-M3-01..06, RG-07..12, RG-22 |
| Dépendances | M1 TESTÉ (projets), M2 TESTÉ (liens indicateurs logframe futurs) |

## 2. Objectif

Gérer référentiel indicateurs, baselines, unités, méthodes de calcul, fréquences, désagrégations, cibles périodiques, réalisations validées et calculs d’atteinte.

## 3. Règles métier

| Réf. | Règle | Implémentation cible |
|---|---|---|
| BF-M3-01 | Indicateur: code, intitulé, définition, unité, niveau, source | entité Indicator |
| BF-M3-02 | Baseline, fréquence, sens, méthode calcul | champs Indicator |
| BF-M3-03 | Cibles globales/périodiques | IndicatorTarget |
| BF-M3-04 | Désagrégations (sexe, âge, région, handicap...) | IndicatorDisaggregation |
| BF-M3-05 | Réalisations validées et version calcul | IndicatorRealisation + workflow validation |
| BF-M3-06 | Atteinte = réalisation validée période / cible même période * 100 | calcul performance |
| RG-08 | Périodes cible même granularité ne se chevauchent pas | validation service/DB |
| RG-09 | Taux atteinte = réalisation validée/cible*100 ; cible nulle/absente = N/A | performance endpoint |
| RG-12 | Direction DECREASE => formule paramétrée, pas ratio simple auto | calculationMethod/direction |
| RG-22 | Réalisations officielles issues données validées ; saisie manuelle autorisée et auditée | workflow + audit |

## 4. Endpoints Catalogue §4 (cible)

| Méthode | Endpoint | Fonction | Droits |
|---:|---|---|---|
| GET | /indicators | q,level,projectId,unit,page,size | SE/lecture autorisée |
| POST | /indicators | créer indicateur | SE |
| GET | /indicators/{indicatorId} | fiche + paramètres calcul | Périmètre projet |
| PATCH | /indicators/{indicatorId} | modifier métadonnées/versionner formule | SE |
| GET | /indicators/{indicatorId}/targets | cibles par période | SE/CP |
| POST | /indicators/{indicatorId}/targets | créer cible | SE/CP |
| PATCH | /targets/{targetId} | corriger cible | SE habilité |
| DELETE | /targets/{targetId} | désactiver cible non utilisée | SE habilité |
| POST | /indicators/{indicatorId}/disaggregations | définir dimensions | SE |
| GET | /indicators/{indicatorId}/disaggregations | lister dimensions | SE |
| POST | /indicators/{indicatorId}/realisations | enregistrer réalisation manuelle autorisée | SE habilité |
| GET | /indicators/{indicatorId}/realisations | période, statut, zone, source | SE/CP |
| GET | /realisations/{realisationId} | détail/provenance | SE |
| POST | /realisations/{realisationId}/validate | valider réalisation | SE validateur |
| POST | /realisations/{realisationId}/reject | rejeter avec motif | SE validateur |
| POST | /indicators/{indicatorId}/recalculate | recalculer selon version formule | SE/système |
| GET | /indicators/{indicatorId}/performance | atteinte, écart, baseline, tendance | SE/CP |
| GET | /indicators/{indicatorId}/history | historique valeurs/versions | SE |
| GET | /indicators/{indicatorId}/export | CSV/XLSX/PDF selon droits | SE |

## 5. Modèle (brouillon)

- `indicators` : project_id, code, title, definition, level, unit, baseline, frequency, direction, calculation_method, source, active, version.
- `indicator_targets` : indicator_id, period_type, period_start, period_end, target_value, active/version.
- `indicator_disaggregations` : indicator_id, dimension, values/options.
- `indicator_realisations` : indicator_id, period_start/end, value, status (DRAFT/SUBMITTED/VALIDATED/REJECTED), source, manual, actor, validated_by, reason.
- `indicator_calculation_versions` / history.

## 6. Permissions (brouillon)

`indicator:read/create/update/manage_targets/manage_disaggregations/create_realisation/validate_realisation/recalculate/export`.

## 7. Décisions initiales

| ID | Défaut proposé |
|---|---|
| M3-V01 | Formule calcul: SUM_VALIDATED par défaut, version simple sur Indicator |
| M3-V02 | Chevauchement cibles: rejet 409 même periodType/granularité |
| M3-V03 | Export initial json/csv simple, pdf/xlsx stub ou basique |
| M3-V04 | Saisie manuelle autorisée pour SE habilité, audit obligatoire |

## 8. Lots

M3-E0 cadrage, M3-E1 migrations/entités/repos/permissions, M3-E2 CRUD indicateurs/cibles/désagrégations, M3-E3 réalisations/workflow/performance/export/tests/recette.
