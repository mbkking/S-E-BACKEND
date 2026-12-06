<!-- ADR M11 services transversaux. -->
# ADR-0025 - Modele M11 services transversaux

## Statut
Accepte (2026-12-04) - finalise MVP (2026-12-06, arbitrages utilisateur confirmes).

## Contexte
Catalogue ?12 p.37-38 definit reporting, imports, exports, parametres et preferences notifications avec regles d'async job, figement rapport publie, respect perimetre/confidentialite, bilan import ligne par ligne, et notifications sans PII sensible. ?13.1 p.39 identifie entites transversales Notification, Report, ImportJob, AuditEvent, OrganizationSetting.

## Decisions (arbitrages valides)
- **M11-V01** : MVP borne synchrone (pas de worker/queue). Jobs persistants avec statut/progression/dates/erreur/resultat/reference artefact.
- **M11-V02** : import CSV/XLSX/XLS reel, ligne par ligne, erreurs partielles, idempotence `SHA-256 + type + demandeur`. Types finalises MVP : `projects, beneficiaries, indicators, regions, departments, communes, villages`.
- **M11-V03** : cles metier import : projet=`organisation+code` ; beneficiaire=`organisation+nationalIdRef` quand present (sinon creation) ; indicateur=`projet+code` obligatoire.
- **M11-V04** : rapports reels depuis donnees metier (PROJECT/INDICATORS/REALISATIONS/BENEFICIARIES/RISKS/ACTIVITIES/EVALUATIONS), formats JSON/CSV/XLSX/PDF simples. Workflow `DRAFT -> IN_REVIEW -> APPROVED/REJECTED -> PUBLISHED`.
- **M11-V05** : partage rapport explicite (cible utilisateur ou role stocke), permission/expiration/revocation/historique. Resolution effective utilisateur uniquement. BAIL autorise seulement en partage explicite de rapport precis, jamais en acces global projet.
- **M11-V06** : parametres non secrets (garde-fou secrets) + risk-matrix persistee ; preferences notifications persistees sans livraison reelle.

## Consequences
- Les imports/rapports sont operationnels en MVP synchrone; un worker async reste une evolution.
- Les templates PDF/DOCX metier avances et la resolution de partage par role reel necessitent validation metier complementaire.
