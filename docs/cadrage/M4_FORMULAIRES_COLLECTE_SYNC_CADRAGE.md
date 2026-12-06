<!-- Document M4_FORMULAIRES_COLLECTE_SYNC_CADRAGE.md : cadrage du Module 4 Formulaires, collecte, workflow et synchronisation offline. -->
# Cadrage — Module 4 (M4) Formulaires, collecte, workflow et synchronisation offline

## 1. Métadonnées

| Élément | Valeur |
|---|---|
| Module | M4 — Formulaires, collecte, workflow et synchronisation offline |
| Branche | `m4-formulaires-collecte-sync` |
| Statut | FINALISÉ / TESTÉ (M4-FINAL, 2026-12-06) |
| Date | 2026-12-02 (cadrage) ; 2026-12-06 (finalisation) |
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
| BF-M4-07 | Import Excel/CSV avec rapport erreurs | import réel Apache POI/commons-csv, erreurs par ligne, idempotence (`collection_import_jobs`) |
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
| GET | /submissions | lister soumissions (`assignedToMe`, `projectId`, `formId`, `status`) | SUP/SE/agent affecté |
| GET | /submissions/{submissionId} | détail | Périmètre projet |
| GET | /submissions/{submissionId}/attachments | pièces jointes d'une collecte | Périmètre projet |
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
| POST | /attachments/upload-init | initialiser téléversement (fragments) | Utilisateur autorisé |
| POST | /attachments/upload | téléversement multipart direct | Utilisateur autorisé |
| PUT | /attachments/{attachmentId}/chunks/{chunkNo} | envoyer fragment réel | Propriétaire |
| POST | /attachments/{attachmentId}/complete | finaliser (hash SHA-256, taille, assemblage) | Propriétaire |
| GET | /attachments/{attachmentId} | métadonnées | Propriétaire/périmètre projet |
| GET | /attachments/{attachmentId}/download | téléchargement sécurisé | Propriétaire/périmètre projet |
| DELETE | /attachments/{attachmentId} | supprimer une pièce jointe | Propriétaire |
| POST | /imports/collections | import CSV/XLSX/XLS réel | SE |
| GET | /imports/collections/{jobId} | état et rapport d'erreurs de l'import | Créateur/SE |

## 5. Décisions (validées / finalisées)

| ID | Défaut proposé | Statut |
|---|---|---|
| M4-V01 | Questions/règles stockées en JSONB (`draftSchemaJson`, `schemaJson`, `payload`) pour flexibilité MVP | VALIDÉ — types/options/ordre/sections/conditions contrôlés côté serveur |
| M4-V02 | Workflow implémenté en machine d'état stricte côté service, historique append-only | VALIDÉ — rejet/correction non terminaux, décisions motivées |
| M4-V03 | Attachments : stockage réel, fragments, hash SHA-256, type/taille, reprise, nettoyage, téléchargement sécurisé | VALIDÉ — via `ObjectStorageService` M10 ; antivirus hors périmètre |
| M4-V04 | `/sync/batch` idempotent par `clientUuid` ; `GET /sync/status` basé sur receipts device propriétaire | VALIDÉ — `sync_devices` + `owner_id`, rejets rejouables |
| M4-V05 | Import collections réel CSV/XLSX/XLS, rapport d'erreurs par ligne, idempotence | VALIDÉ — Apache POI + commons-csv, `collection_import_jobs` |
| M4-V06 | PWA/IndexedDB hors backend ; API fournit contrats offline-package/sync | HORS LOT client |

## 6. Lots

- M4-E0 : cadrage + ADR + SUIVI.
- M4-E1 : migrations V22/V23, entités/repos/permissions.
- M4-E2 : forms/questions/validate/publish/versions/offline-package.
- M4-E3 : submissions/workflow/history/corrections.
- M4-E4 : sync/batch/status, attachments réels, import réel.
- M4-E5 : tests intégration, recette, OpenAPI baseline.
- M4-FINAL (2026-12-06) : V56 additive, métadonnées de collecte, validation serveur des réponses, propriété des appareils, pièces jointes réelles (M10), import CSV/Excel réel, documentation et recette finalisées.

## 7. Risques

- Volume fonctionnel élevé (module le plus large jusqu'ici).
- Les pièces jointes sont réellement stockées (M10) avec type/taille/hash ; l'antivirus et la PWA offline restent hors périmètre backend.
- L'import est partiel par conception : les lignes valides sont conservées, les erreurs sont rapportées par ligne (pas d'atomicité globale).
- Règles conditionnelles formulaires bornées (`showIf`/`visibleIf` : `equals`, `notEquals`, `in`) ; un moteur avancé reste hors périmètre.
- Un appareil de synchronisation appartient au premier utilisateur qui le revendique ; un identifiant d'appareil partagé est refusé (anti-IDOR).
