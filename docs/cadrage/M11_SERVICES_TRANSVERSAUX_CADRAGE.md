<!-- Document de cadrage M11 Services transversaux. -->
# Cadrage M11 - Services transversaux (reporting, imports, exports, parametres)

## Metadonnees
- Module : M11 - Services transversaux
- Source : Catalogue API ?12 p.37-38 ; entites transversales ?13.1 p.39
- Branche : `main` (finalisation)
- Statut : finalise MVP (V36/V37/V43/V68, 2026-12-06)

## Perimetre
Rapports, imports, exports, parametres, preferences notifications, jobs asynchrones/persistants.

## Arbitrages valides / appliques
- M11-V01 : execution synchrone MVP ; jobs persistants (statut, progression, dates, erreur, resultat, reference artefact, annulation).
- M11-V02 : imports CSV/XLSX/XLS reels, ligne par ligne, rapport d'erreurs, idempotence `SHA-256 + type + demandeur`.
- M11-V03 : cles metier import : projet=`organisation+code` ; beneficiaire=`organisation+nationalIdRef` si present sinon creation ; indicateur=`projet+code` obligatoire.
- M11-V04 : rapports reels depuis donnees metier (PROJECT/INDICATORS/REALISATIONS/BENEFICIARIES/RISKS/ACTIVITIES/EVALUATIONS), formats JSON/CSV/XLSX/PDF simples. Workflow `DRAFT -> IN_REVIEW -> APPROVED/REJECTED -> PUBLISHED`.
- M11-V05 : partage rapport explicite (user/role cible stocke), permission/expiration/revocation/historique ; resolution effective utilisateur uniquement ; BAIL uniquement via partage explicite d'un rapport precis (pas d'acces global projet).
- M11-V06 : preferences notifications persistees sans livraison reelle ; secrets interdits dans parametres ordinaires.

## Endpoints principaux
- Rapports : generate/list/get/download/submit/approve/reject/publish/cancel + shares/list/revoke/audit.
- Imports : projects/beneficiaries/indicators/regions/departments/communes/villages + get/errors/cancel.
- Exports : status.
- Settings : get/patch, risk-matrix get/put.
- Notifications : preferences get/put.

## Hors scope / residus
- Worker/queue async reel.
- Templates DOCX/PDF metier avances.
- Resolution partage par role reel (stockage only).
- Livraison notifications reelle.
- Regles d'import metier supplementaires par domaine (realisations/activites/partenaires) a valider.
