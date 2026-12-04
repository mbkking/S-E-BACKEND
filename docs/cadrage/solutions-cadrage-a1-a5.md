# Solutions proposees - Cadrage A1-A5 (a valider)

Statut: PROPOSITION (benchmark externe + contraintes projet). Aucune regle ci-dessous n est contractuelle tant qu elle n est pas validee metier/CDC/Catalogue.

Sources externes consultees:
- OWASP Authorization Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Authorization_Cheat_Sheet.html
- OWASP Session Management Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Session_Management_Cheat_Sheet.html
- OWASP MFA Cheat Sheet: https://cheatsheetseries.owasp.org/cheatsheets/Multifactor_Authentication_Cheat_Sheet.html
- RGPD Art. 5 (minimisation, conservation, integrite/confidentialite): https://gdpr-info.eu/art-5-gdpr/
- RGPD Art. 17 (droit a l effacement, exceptions): https://gdpr-info.eu/art-17-gdpr/

Contraintes projet a respecter (deja en place): RBAC + scope serveur, enveloppe data/meta, RFC9457, audit, pas d invention d endpoints/champs sans decision, N-01..N-09.

## A1.1 - Mappings formule indicateur
- Probleme: boucler la chaine formule -> collecte -> realisation sans ambiguite.
- Proposition MVP: garder le modele M2 (mapping versionne/freeze/feed) comme source de verite; imposer unicite (submissionId,mappingVersionId,indicatorId,period,dimensions); statut submission != APPROVED => aucun posting.
- Cible: ecran/admin API de validation de mapping (dry-run), table de rejeux controles, rapport d anomalies.
- API impact: conserver endpoints M2; ajouter `POST /api/v1/indicator-mappings/{id}/dry-run` (A VALIDER).
- Risque: double comptage. Controle: idempotence + audit + tests integration.

## A1.2 - Partage bailleurs/partenaires (RG-31)
- Probleme: visibilite externe sans fuite inter-projets.
- Proposition MVP (recommandee): ABAC/ReBAC simple par attributs de relation projet (OWASP: preferer attribut/relation au RBAC pur pour regles fines). Ajouter un lien explicite de partage `project_shares` (project_id, principal_type=DONOR|PARTNER_ORG|PARTNER_USER, principal_id, permissions_read_only, expires_at, granted_by).
- Regles: acces lecture seule; scope strict au projet partage; pas d acces nominatif beneficiaire sauf permission explicite deja prevue; audit de chaque acces/export.
- API: `POST/GET/DELETE /api/v1/projects/{projectId}/shares` (A VALIDER), garde par `project:manage`.
- Cible: partage par lot, expiration automatique, revue d acces.

## A1.3 - Parcours post-soumission/review/notifications
- Probleme: tracabilite apres soumission.
- Proposition MVP: conserver workflow M4 (DRAFT/SUBMITTED/APPROVED/REJECTED + motif). A la soumission: evenement outbox; notification in-app aux reviewers scopes. A l approbation/rejet: notifier soumetteur + audit.
- Cible: canaux email/push (M11 delivery), SLA, escalade.
- API: existants M4/M11; ajouter endpoint feed notifications `GET /api/v1/notifications` (A VALIDER) si absent.

## A1.4 - Consultation pieces jointes / reprise upload
- Probleme: uploads lourds/instables terrain.
- Proposition MVP: conserver M10 (init/content/finalize/download-url). Ajouter `GET /api/v1/documents/{id}/upload-status` (bytes recus, etat), `POST /upload-abort`, reprise par ranges/chunks.
- Cible: upload multipart S3/MinIO (presigned parts), antivirus asynchrone obligatoire avant AVAILABLE.
- Securite: controle taille/MIME/hash, URL signee courte duree, jamais URL publique permanente.

## A1.6 - Idempotence generale/offline
- Probleme: retries reseau/mobile.
- Proposition MVP: generaliser `Idempotency-Key` (header) pour POST critiques (submissions/imports/jobs) + contrainte unique (scope, key, endpoint, acteur) + stockage reponse.
- Existant: sync M4 (clientUuid) et imports M11 deja idempotents.
- Cible: TTL configurable, conflit 409 si meme cle/payload different.

## A1.7 - Privacy/anonymisation/effacement (RGPD)
- Probleme: droits personne + minimisation + conservation.
- Proposition MVP: registre des categories de donnees + base legale + duree conservation par type; pseudonymisation des identifiants sensibles en export; droit d acces/rectification via endpoints existants.
- Effacement (A VALIDER juridiquement): workflow `erasure_request` (demande, verification, approbation DPO/admin, execution, preuve). Suppression logique/anonymisation des PII; conserver donnees agregees/statistiques non identifiantes (Art. 89 possible) et preuves legales minimales (Art. 17.3).
- API: `POST /api/v1/privacy/erasure-requests`, `POST /{id}/approve`, `POST /{id}/execute` (A VALIDER), tout audite.
- Interdits: suppression physique silencieuse; effacement cassant l integrite comptable/indicateurs sans strategie.

## A2.5 - Workflow rapports + gabarits bailleurs
- Probleme: validation et formats bailleurs.
- Proposition MVP: etats `DRAFT -> IN_REVIEW -> APPROVED -> PUBLISHED/EXPORTED` + commentaire/motif + audit; gabarit = metadonnees (type, sections, format).
- Cible: generation PDF/XLSX par gabarit, version de gabarit, signature/validation finale.
- API: `POST /reports/{id}/submit`, `/approve`, `/reject`, `/publish` (A VALIDER) en plus de generate/status/download existants.

## A2.6 - Delegations d approbation
- Probleme: absence d un valideur.
- Proposition MVP: table `approval_delegations` (delegator, delegate, scope projet/module, date debut/fin, motif, active). Le garde verifie permission + (role direct OU delegation active non expiree).
- Regles: pas d auto-delegation, pas d elevation au-dela des permissions du delegue, audit create/revoke/usage.
- API: `POST/GET/DELETE /api/v1/delegations` (A VALIDER).

## A2.7 - MFA / appareils / sessions (complet)
- Probleme: durcir comptes sensibles.
- Proposition MVP (aligner existant): TOTP deja present; definir politique "MFA obligatoire pour ADMIN/roles sensibles" (A VALIDER). Ajouter gestion appareils de confiance (empreinte, nom, lastSeen, revoke) et re-auth pour actions sensibles.
- Sessions: rotation refresh deja en place; ajouter idle/absolute timeout explicites, revocation globale "sauf session courante", notification nouveau device.
- Securite (OWASP MFA/Session): pas de SMS prioritaire; backup codes a usage unique; rate limit sur verify MFA; invalidation session apres reset MFA/password.

## A2.10 - Budget (perimetre)
- Probleme: perimetre non arbitre.
- Proposition MVP (light, si valide): lignes budgetaires par projet (code, libelle, montant prevu, devise, periode) + suivi depense simple (montant engage/realise) sans comptabilite generale.
- Cible: workflow depenses, pieces justificatives, controle seuil, import compta.
- API: `/api/v1/projects/{id}/budget-lines`, `/expenses` (A VALIDER). RBAC: `budget:read/manage` (nouvelles permissions a arbitrer).

## A3 - Priorite P2
- A3.1 Dashboards consolidation: agregats materialises (vues/materialized views) + filtres scope; cache invalide par evenements.
- A3.2 Rate limiting/CAPTCHA: conserver rate limiting applicatif; ajouter seuils par endpoint sensible + CAPTCHA adaptatif seulement apres N echecs (dependance front/produit).
- A3.3 Restauration/PRA: backups PostgreSQL chiffres + test restauration planifie + RPO/RTO documentes (ops).
- A3.4 RGPD: voir A1.7.
- A3.5 Documentation exploitation: runbook deploiement, variables env, rotation secrets, backup/restore, incidents.
- A3.6 Accessibilite/i18n: hors backend; exposer messages/codes stables.

## A4 - Harmonisation
- A4.1 Jobs: garder `GET /api/v1/exports/{jobId}` canonique; marquer les autres comme alias de compatibilite en OpenAPI.
- A4.2 Enums: publier table de reference + mapping legacy; ne pas casser valeurs existantes.
- A4.3 Routes historiques CDC: n ajouter que si contrat prouve; sinon documenter absence.
- A4.4 Depots fichiers: migrer attachments M4 vers ObjectStorageService M10 (id logique unique), conserver compat lecture.
- A4.5 Tests: matrice endpoints critiques x 200/400/401/403/404/409 + Postman.

## A5 - Decisions a trancher (minimum pour gel)
1. Modele de partage (project_shares) et roles externes autorises.
2. Politique RGPD: base legale, durees, anonymisation vs suppression, validateur.
3. Workflow rapport et formats/gabarits obligatoires.
4. Regles delegation (qui peut deleguer, duree max, perimetre).
5. Politique MFA (obligatoire pour quels roles, enrollment, recovery).
6. Budget: hors scope ou module light.
7. Visibilite transversale recommandations/evaluations sans projectId.

## Ordre d implementation recommande (apres validation)
1. A1.7 politique donnees (decision) + A2.7 politique MFA/sessions.
2. A1.2 partage projet (faible risque si read-only scope).
3. A2.5/A2.6 workflows metier.
4. A1.4 reprise upload + A4.4 unification fichiers.
5. A2.10 budget (si valide).
