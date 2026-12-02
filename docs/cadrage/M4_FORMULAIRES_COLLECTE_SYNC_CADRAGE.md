<!-- Document M4_FORMULAIRES_COLLECTE_SYNC_CADRAGE.md : cadrage du Module 4 Formulaires, collecte, workflow et synchronisation offline. -->
# Cadrage — Module 4 (M4) Formulaires, collecte, workflow et synchronisation offline

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M4 — Formulaires, collecte, workflow et synchronisation offline |
| Branche | `m4-formulaires-collecte-sync` |
| Statut | EN_COURS (E0 cadrage) |
| Date | 2026-12-02 |
| Sources | `Catalogue_API.pdf` §5 p.17-20, §A2.4/A4.1/A4.4 ; `Cahier_des_charges.pdf` BF-M4-01..08 p.5-6, CU-M4 p.15-16, SC-M4-01 p.50 |
| Dépendances | M1 TESTÉ (projets/zones), M3 TESTÉ (indicateurs liés optionnels) |

## 2. Objectif (SOURCE Catalogue §5)

Concevoir et publier des formulaires dynamiques, collecter sur mobile/PWA, enregistrer GPS et médias, travailler hors connexion, synchroniser sans doublon et valider les soumissions.

## 3. Règles métier (SOURCE Catalogue §5 / CDC)

| Réf. | Règle | Cible implémentation |
|---|---|---|
| BF-M4-01 | Questions typées texte/nombre/date/choix unique/multiple/booléen/GPS/photo/fichier ; règles conditionnelles et champs obligatoires | modèle FormQuestion + validation |
| BF-M4-02/03 | Collecte mobile/PWA, brouillons offline IndexedDB | HORS LOT client PWA ; API supporte brouillon/sync |
| BF-M4-04/08 | Synchronisation soumissions/médias, dédup via clientUuid/idempotence | POST /sync/batch idempotent |
| BF-M4-05 | GPS, photos, date, lieu | champs soumission + attachements métadonnées |
| BF-M4-06 | Contrôles rejoués côté serveur | validation serveur à la soumission/sync |
| BF-M4-07 | Import Excel/CSV avec rapport erreurs | stub/lot dédié (À VALIDER) |
| Règle workflow | BROUILLON -> SOUMISE -> VALIDEE_SUPERVISEUR -> VALIDEE ou REJETEE/A_CORRIGER | machine d'état service |
| Règle séparation | Validateur final différent de l'agent créateur | contrôle service |
| Règle rejet | Rejet/retour exige motif, auteur, date, version | SubmissionDecision/history |
| Règle verrouillage | Validation finale verrouille version ; correction par nouvelle version/écriture compensatrice | nouvelle version corrective |
| Règle sync | Même clientUuid reçu plusieurs fois ne crée qu'une soumission ; réponses ACCEPTED/DUPLICATE/CONFLICT/REJECTED | SyncReceipt |

## 4. Endpoints Catalogue §5 (cible)

| Méthode | Endpoint | Fonction | Droits |
|---:|---|---|---|
| GET | /forms | lister formulaires | SE/SUP/AGENT selon affectation |
| POST | /forms | créer formulaire brouillon | SE |
| GET | /forms/{formId} | structure, règles, version publiée | Périmètre projet |
| PATCH | /forms/{formId} | modifier brouillon | SE |
| POST | /forms/{formId}/questions | ajouter question typée | SE |
| PATCH | /forms/{formId}/questions/{questionId} | modifier question brouillon | SE |
| DELETE | /forms/{formId}/questions/{questionId} | retirer question brouillon | SE |
| POST | /forms/{formId}/validate | valider structure et règles | SE |
| POST | /forms/{formId}/publish | publier version immuable | SE habilité |
| GET | /forms/{formId}/versions | historique versions | SE |
| GET | /forms/{formId}/offline-package | formulaire+référentiels préchargeables | Agent affecté |
| POST | /submissions | créer/enregistrer soumission online | Agent affecté |
| GET | /submissions | lister soumissions | SUP/SE |
| GET | /submissions/{submissionId} | détail | Périmètre projet |
| PATCH | /submissions/{id}/draft | modifier brouillon | Créateur |
| POST | /submissions/{id}/submit | soumettre validation N1 | Créateur |
| POST | /submissions/{id}/validate-supervisor | validation N1 | SUP |
| POST | /submissions/{id}/validate | validation finale N2 | SE |
| POST | /submissions/{id}/reject | rejeter avec motif | SUP/SE selon niveau |
| POST | /submissions/{id}/request-correction | retourner à corriger | SUP/SE |
| POST | /submissions/{id}/corrections | créer version corrective | Créateur autorisé |
| GET | /submissions/{id}/history | historique workflow/versions | Périmètre projet |
| POST | /sync/batch | synchroniser lots offline | Agent authentifié |
| GET | /sync/status | état éléments en attente device | Agent propriétaire |
| POST | /attachments/upload-init | initialiser téléversement | Utilisateur autorisé |
| PUT | /attachments/{attachmentId}/chunks/{chunkNo} | envoyer fragment | Propriétaire |
| POST | /attachments/{attachmentId}/complete | finaliser hash/antivirus | Propriétaire |
| POST | /imports/collections | import Excel/CSV async | SE |
| GET | /imports/{jobId} | état import | Créateur/SE |

## 5. Décisions initiales (À VALIDER)

| ID | Défaut proposé | Statut |
|---|---|---|
| M4-V01 | Questions/règles stockées en JSONB (`question_schema`, `rule_schema`, `payload`) pour flexibilité MVP | À VALIDER |
| M4-V02 | Workflow implémenté en machine d'état stricte côté service, historique append-only | À VALIDER |
| M4-V03 | Attachments MVP : métadonnées + upload simple endpoint ; chunked/reprise/antivirus avancé stub ou lot ultérieur | À VALIDER |
| M4-V04 | `/sync/batch` idempotent par `clientUuid` ; `GET /sync/status` basé sur receipts device | À VALIDER |
| M4-V05 | Imports collections MVP : endpoint accepté + job SYNCHRONOUS simplifié ou stub explicite | À VALIDER |
| M4-V06 | PWA/IndexedDB hors backend ; API fournit contrats offline-package/sync | HORS LOT client |

## 6. Lots

- M4-E0 : cadrage + ADR + SUIVI.
- M4-E1 : migrations V22/V23, entités/repos/permissions.
- M4-E2 : forms/questions/validate/publish/versions/offline-package.
- M4-E3 : submissions/workflow/history/corrections.
- M4-E4 : sync/batch/status, attachments MVP, import stub.
- M4-E5 : tests intégration, recette, OpenAPI baseline.

## 7. Risques

- Volume fonctionnel élevé (module le plus large jusqu'ici).
- Attachments chunked/antivirus et PWA offline nécessitent infra/client ; risque de sur-promesse si non borné.
- Règles conditionnelles formulaires peuvent devenir un mini-moteur ; MVP doit rester borné et testable.
