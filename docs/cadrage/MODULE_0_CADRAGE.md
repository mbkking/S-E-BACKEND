<!-- Document MODULE_0_CADRAGE.md du projet S&E. -->
# Module 0 — Cadrage du socle commun

**Projet :** plateforme de suivi-évaluation ONG
**Lot :** E0 — Lecture, analyse croisée et cadrage
**Date :** 2026-11-30
**Statut :** VALIDÉ — décisions B-01 à B-14 acceptées le 2026-11-30 ; **8 arbitrages de finalisation du Module 0 validés et appliqués le 2026-12-05** (V52)
**Documents de référence :**

- `Catalogue_API.pdf`, version 1.1, 67 pages (catalogue initial p. 1–44 + addendum p. 45–67).
- `Cahier_des_charge.pdf`, 62 pages.

**Convention de lecture utilisée dans ce document :**

| Marqueur | Signification |
|---|---|
| `SOURCE` | Information explicitement présente dans un document, avec page/section. |
| `COMPLÉMENT` | Proposition d'ajout non explicitement demandée par les documents. |
| `HYPOTHÈSE` | Interprétation nécessaire pour avancer, à confirmer. |
| `À VALIDER` | Décision métier, sécurité ou architecture à arbitrer avant développement. |
| `HORS LOT` | Élément identifié mais hors du premier incrément « Module 0 — Socle ». |

---

## 1. Synthèse croisée des chapitres 0 et 1

### 1.1 Chapitre 0 — Conventions et contrats communs

| Sujet | Catalogue (`SOURCE`) | Cahier des charges (`SOURCE`) | Convergence / écart | Décision proposée |
|---|---|---|---|---|
| Enveloppe de réponse | Cat. p. 3 §0.1 : `data` + `meta` avec `requestId` UUID et `timestamp` ISO-8601 UTC. | Non détaillé ; NFR-SEC-04 exige des erreurs normalisées (p. 9). | Le catalogue est la référence de contrat. | Implémenter une enveloppe générique `ApiResponse<T>` et `PageResponse<T>`. |
| Listes paginées | Cat. p. 3 §0.1 : `data.content`, `meta.page`, `size`, `totalElements`, `totalPages`, `sort`. | Aucun contrat de pagination détaillé. | Le catalogue précise la forme exacte. | `page` commence à 0 ; `size` par défaut 20, plafonné (proposition : 100). |
| Tri | Cat. p. 4 §0.3 : tri limité aux champs explicitement autorisés. | Non détaillé. | Une liste blanche par endpoint est nécessaire. | `SortWhitelist` par ressource ; tri invalide → 400. |
| Erreurs | Cat. p. 3–4 §0.2 : RFC 9457, `code` applicatif, `fieldErrors`, `requestId`. | NFR-SEC-04 (p. 9) : erreurs normalisées. | Convergence. | `ProblemDetail` enrichi ; aucun détail interne sur 500. |
| Codes HTTP | Cat. p. 3–4 §0.2 : 200, 201, 202, 204, 400, 401, 403, 404, 409, 413, 415, 429, 500. | Non détaillé. | Le catalogue est la référence. | Centraliser le mapping dans `GlobalExceptionHandler`. |
| Horodatage | Cat. p. 3 §0.1 et p. 40 §14.2 : date serveur UTC. | NFR-AUD-01 (p. 10) : date serveur UTC. | Convergence. | `timestamptz` en base ; `Clock` injecté ; sérialisation ISO-8601 UTC. |
| Traçabilité | Cat. p. 4 §0.3 et p. 40 §14.2 : acteur, date, `correlationId`, action, entité, avant/après minimisés, motif. | NFR-AUD-01 et RG-30 (p. 10–12). | Convergence forte. | Journal d'audit append-only + `requestId`/`correlationId` dans les logs. |
| Autorisation serveur | Cat. p. 4 §0.3 : contrôle à chaque requête, même si le frontend masque les boutons. | NFR-SEC-02 (p. 8–9) : RBAC + périmètre à chaque requête, refus par défaut. | Convergence. | Filtre de sécurité + méthode `@PreAuthorize` + `ScopeGuard`. |
| Verrouillage optimiste | Cat. p. 4 §0.3 : `version` ou `ETag`/`If-Match`. | Non détaillé. | Deux mécanismes possibles ; il faut choisir. | `version` dans les DTO + support `If-Match` ; 409 en cas de conflit. |
| Idempotence | Cat. p. 51 A1.6 : `Idempotency-Key` pour les créations offline rejouables. | NFR-OFF-02 (p. 9) : idempotence, pas d'écrasement silencieux. | Surtout utile aux modules de collecte. | `HORS LOT` du socle ; prévoir le filtre commun plus tard. |
| Préfixe d'API | Cat. p. 3 §0.2 montre `instance: "/api/v1/projects"`. | Non détaillé. | Les endpoints du catalogue sont affichés sans préfixe. | `COMPLÉMENT` : exposer `/api/v1/**` et documenter la convention. |
| 403 vs 404 | Cat. p. 3 §0.2 et p. 42 API-SEC-01 : 403 ou 404 masqué selon politique. | Cahier p. 51 : ne pas exposer l'existence d'une ressource hors périmètre. | Les deux documents laissent le choix. | `VALIDÉ` : 403 pour droit manquant sur ressource connue ; 404 pour ressource hors périmètre/inconnue. |
| `requestId` / `correlationId` | Cat. p. 4 et p. 44 : ajouter `correlationId`, propager dans logs et jobs. | NFR-AUD-01 : `correlationId`. | Les deux termes coexistent. | `COMPLÉMENT` : `requestId` généré par requête ; `X-Correlation-Id` accepté pour le chaînage inter-appels. |

### 1.2 Chapitre 1 — Authentification, RBAC et administration

| Domaine | Catalogue (`SOURCE`) | Cahier des charges (`SOURCE`) | Statut proposé pour le Module 0 |
|---|---|---|---|
| Authentification de base | Cat. p. 5 §1 : `login`, `refresh`, `logout`, `forgot-password`, `reset-password`, `change-password`, `me`. | NFR-SEC-01/03 (p. 8–9), diagramme de séquence 11 (p. 35). | `INCLUS` — cœur du lot E3/E4. |
| JWT + refresh rotatif | Cat. p. 5 : JWT court, refresh rotatif/révocable, stockage sécurisé. | NFR-SEC-03 (p. 9). | `INCLUS` — E3. |
| Hachage mot de passe | Cat. p. 5 : Argon2id ou BCrypt. | NFR-SEC-01 (p. 8). | `INCLUS` — Argon2id proposé, BCrypt en repli. |
| Verrouillage / récupération | Cat. p. 5 et A2.7 p. 57–58. | NFR-SEC-01 (p. 8). | `INCLUS` — verrouillage temporaire + reset à jeton usage unique. |
| Utilisateurs | Cat. p. 6 : liste, création, détail, modification, activation/désactivation. | Profils p. 3–4 ; PG-04-01 etc. | `INCLUS` — E6. |
| Rôles / permissions | Cat. p. 6 : CRUD rôles, remplacement des permissions, catalogue des permissions. | Profils p. 3–4 ; RG-30 ; matrice p. 41 du catalogue. | `INCLUS` — E2/E6. |
| Multi-rôles + périmètres | Cat. p. 5–6 : plusieurs rôles, limités par organisation, projet, zone. | Hypothèse p. 4 ; MLD p. 55 (`utilisateur_role` avec `projet_id`). | `INCLUS` — modèle validé (B-01/B-02/B-03). |
| Refus par défaut | Cat. p. 5. | NFR-SEC-02 (p. 8–9). | `INCLUS` — E5. |
| ADMIN sans accès nominatif | Cat. p. 5 et matrice p. 41. | Cahier p. 3 : « aucun accès métier nominatif implicite ». | `VALIDÉ` — ADMIN strictement technique (V52) : `project:read_metadata` uniquement pour le projet ; aucune lecture/écriture métier. |
| Audit | Cat. p. 7 : `GET /audit`, `GET /audit/{eventId}` ; p. 40. | NFR-AUD-01 et RG-30. | `INCLUS` — E7. ADMIN `audit:read_all` (global) ; DIR `audit:read` limité à son organisation ; événements immuables. |
| Référentiels géographiques | Cat. p. 6 : lecture régions/départements/communes/villages ; A2.1 p. 53–54 : administration/import. | BF-M1-04 (p. 4) ; MLD p. 55. | `DÉPENDANCE` : schéma nécessaire au périmètre zone ; CRUD/import `HORS LOT` P1. |
| Bailleurs / partenaires | Cat. p. 6–7 et A2.2 p. 54. | BF-M1-03 (p. 4). | `HORS LOT` — M1. |
| Notifications | Cat. p. 7 et §12 p. 37. | Transversal. | `HORS LOT` — P1, après le socle. |
| Santé / supervision | Cat. p. 7 : `GET /health`. | NFR-AVL-01 (p. 9). | `INCLUS` minimal — E1. |
| Paramètres | Cat. §12 p. 37–38 : `GET/PATCH /settings`. | Non détaillé. | `HORS LOT` — P1/P2. |
| Invitations / première connexion | Cat. A2.7 p. 57–58. | Non détaillé. | `VALIDÉ` : invitations en P1 (E9). |
| Sessions / appareils | Cat. A2.7 p. 58. | Non détaillé. | `INCLUS` — sessions et révocation immédiate livrées (A-12) ; appareils (`A-13`) en P1. |
| MFA | Cat. A2.7 p. 58 ; Cahier p. 58 §13.1. | « Recommandé pour comptes privilégiés », rôles à configurer. | `INCLUS` — MFA TOTP livré : secret chiffré (AES-GCM, clé hors base), 8 codes de secours hachés à usage unique, rate limit. |
| Délégations | Cat. A2.6 p. 57. | Non détaillé. | `HORS LOT` — P1 : désactivées par `app.features.delegations-enabled=false`, endpoints 501. |
| Protection des données / privacy | Cat. A1.7 p. 52–53. | NFR-DAT-01 (p. 9) ; analyse critique p. 59–60. | `HORS LOT` — P2, dépend d'arbitrages juridiques HAPDP. |

### 1.3 Alignement des profils entre les deux documents

| Profil | Catalogue (p. 41) | Cahier (p. 3–4 et p. 59) | Convergence / écart | Points à valider |
|---|---|---|---|---|
| `ADMIN` / Administrateur système | Comptes, rôles, paramètres, référentiels, audit technique ; pas d'accès nominatif implicite. | Gérer comptes, paramètres, rôles et accès ; aucun accès métier nominatif implicite. | Convergence. | Droit de voir les métadonnées projet nécessaires à l'affectation de périmètre. |
| `DIR` / Directeur exécutif | Lecture globale du portefeuille, approbations et décisions ; données personnelles agrégées. | Lecture globale, approbations déléguées. | Convergence. | Périmètre « global » = organisation unique ou multi-organisations ? |
| `COORD` / Coordonnateur programmes | Projets du périmètre, supervision, consolidation régionale. | Périmètre organisationnel autorisé. | Convergence. | Le périmètre régional est-il une zone ou une organisation ? |
| `CP` / Chef de projet | Gestion des projets dont il est responsable : activités, équipe, risques, actions correctives, documents. | Même rôle, noté `CP`. | Convergence ; code à normaliser. | Code officiel : `CP` ou `CHEF_DE_PROJET` ? |
| `SE` / Responsable S&E | Cadre logique, indicateurs, formulaires, validations N2, qualité, évaluations, rapports. | Même rôle ; validation de second niveau. | Convergence. | Accès nominatif aux bénéficiaires : non explicite ; proposé « non ». |
| `SUP` / Superviseur terrain | Équipe et zones affectées, affectations, validation N1, retours. | Même rôle. | Convergence. | Périmètre zone obligatoire ? |
| `AGENT` / Agent de terrain | Créer/soumettre collectes, bénéficiaires et preuves ; pas de validation finale de ses propres soumissions. | Même rôle ; ne modifie pas les données verrouillées. | Convergence. | Un agent peut-il consulter les bénéficiaires hors de ses zones ? Proposé : non. |
| `FIN` / Responsable financier | Consultation des budgets et agrégats financiers autorisés. | Consultation limitée « si la fonction est activée ». | Convergence conditionnelle. | La fonction financière est-elle activée en V1 ? |
| `BAIL` / Bailleur-partenaire | Lecture seule des projets, rapports et documents explicitement partagés. | Lecture seule sur ressources publiées/partagées. | Convergence ; RG-31. | `BAIL` couvre-t-il bailleurs et partenaires, ou deux rôles distincts ? |

**Point structurant :** les documents utilisent parfois des capacités (« approbateur », « validateur », « gestionnaire de partage », « SE habilité ») comme s'il s'agissait de rôles. Le modèle doit les traiter comme des **permissions** ou des règles de séparation des tâches, et non créer un rôle par capacité. Cela évite de figer la matrice et permet l'ajout de rôles sans réécrire le contrôle d'accès.

---

## 2. Matrice de traçabilité

Légende des statuts : `À ANALYSER`, `À FAIRE`, `EN COURS`, `TESTÉ`, `VALIDÉ`, `À VALIDER`, `HORS LOT`.

### 2.1 Conventions et contrats communs

| ID | Exigence et source | Fonctionnalité | Endpoint(s) | Entité/table | Test(s) attendu(s) | Statut |
|---|---|---|---|---|---|---|
| C-01 | Enveloppe `data`/`meta` + `requestId`/`timestamp` — Cat. p. 3 §0.1 | Réponse standard | Tous | — | Sérialisation, présence des champs | À FAIRE |
| C-02 | Pagination 0-based, `size` plafonné, tri autorisé — Cat. p. 3–4 | Pagination et tri | Listes | — | page 0, size max, tri interdit → 400 | À FAIRE |
| C-03 | Erreurs RFC 9457 + `code` + `fieldErrors` + `requestId` — Cat. p. 3–4 ; NFR-SEC-04 | Gestion d'erreurs | Tous | — | 400/401/403/404/409/415/429/500 | À FAIRE |
| C-04 | Codes HTTP normalisés — Cat. p. 3–4 | Mapping HTTP | Tous | — | Contrat par endpoint | À FAIRE |
| C-05 | Traçabilité acteur/date/action/entité/avant-après/motif — Cat. p. 4, p. 40 ; NFR-AUD-01, RG-30 | Audit | Actions sensibles | `audit_events` | Événement créé, données minimisées | À FAIRE |
| C-06 | Verrouillage optimiste `version`/`ETag` — Cat. p. 4 | Concurrence | PATCH/PUT | Colonne `version` | 409 sur version obsolète | À FAIRE |
| C-07 | `correlationId` propagé — Cat. p. 4, p. 44 ; NFR-AUD-01 | Filtre web + MDC | Tous | — | Header/log/audit cohérents | À FAIRE |
| C-08 | Horodatage serveur UTC — Cat. p. 3, p. 40 ; NFR-AUD-01 | Horloge et sérialisation | Tous | `timestamptz` | Format ISO-8601 `Z` | À FAIRE |
| C-09 | Préfixe `/api/v1` — Cat. p. 3 (exemple) | Convention d'URL | Tous | — | OpenAPI et tests | VALIDÉ |
| C-10 | Idempotence des créations rejouables — Cat. p. 51 ; NFR-OFF-02 | `Idempotency-Key` | Créations offline | Table dédiée plus tard | Même clé/même body, clé/payload différent | HORS LOT |
| C-11 | Politique 403/404 anti-énumération — Cat. p. 3, p. 42 ; Cahier p. 51 | Masquage des ressources | Tous | — | 403/404 selon politique | VALIDÉ |

### 2.2 Authentification et sessions

| ID | Exigence et source | Fonctionnalité | Endpoint(s) | Entité/table | Test(s) attendu(s) | Statut |
|---|---|---|---|---|---|---|
| A-01 | Connexion email/mot de passe — Cat. p. 5 | Authentification | `POST /auth/login` | `users`, `auth_sessions`, `refresh_tokens`, `login_attempts` | Succès, échec générique, audit | À FAIRE |
| A-02 | Refresh rotatif atomique — Cat. p. 5 ; NFR-SEC-03 | Rotation | `POST /auth/refresh` | `refresh_tokens` | Rotation, expiration, réutilisation | À FAIRE |
| A-03 | Déconnexion et révocation — Cat. p. 5 | Logout | `POST /auth/logout` | `auth_sessions`, `refresh_tokens` | Token courant révoqué | À FAIRE |
| A-04 | Récupération neutre — Cat. p. 5 | Forgot password | `POST /auth/forgot-password` | `password_reset_tokens` | Réponse identique compte connu/inconnu | À FAIRE |
| A-05 | Reset par jeton usage unique — Cat. p. 5 | Reset password | `POST /auth/reset-password` | `password_reset_tokens` | Expiration, usage unique, audit | À FAIRE |
| A-06 | Changement de mot de passe — Cat. p. 5 | Change password | `POST /auth/change-password` | `users`, `refresh_tokens` | Ancien mot de passe requis ; sessions révoquées | À FAIRE |
| A-07 | Profil, rôles, périmètres, permissions — Cat. p. 5 | Profil courant | `GET /auth/me` | `users`, `user_role_assignments` | Contenu effectif et minimal | À FAIRE |
| A-08 | Validation JWT signature/issuer/audience/expiration/algorithme — Cat. p. 5, p. 40 ; NFR-SEC-03 | Validation JWT | Tous les endpoints protégés | — | Token altéré/expiré/mauvais issuer → 401 | À FAIRE |
| A-09 | Argon2id ou BCrypt — Cat. p. 5 ; NFR-SEC-01 | Hachage | Login/change/reset | `users.password_hash` | Hash non réversible, upgrade | VALIDÉ |
| A-10 | Limitation de débit login/reset — Cat. p. 5 ; NFR-SEC-04 | Rate limiting | Login/forgot/reset | Mémoire/Redis | 429, pas de lockout global facile | VALIDÉ |
| A-11 | Verrouillage temporaire et déverrouillage — Cat. p. 5, A2.7 p. 57–58 ; NFR-SEC-01 | Anti-bruteforce | Login, `POST /users/{id}/unlock` | `users.locked_until`, `login_attempts` | Lock après N échecs, unlock admin | À FAIRE |
| A-12 | Sessions listables/révocables — Cat. A2.7 p. 58 | Gestion sessions | `GET /auth/sessions`, `DELETE /auth/sessions/{id}`, `POST /auth/sessions/revoke-others` | `auth_sessions` | Révocation ciblée/globale | VALIDÉ |
| A-13 | Appareils reconnus — Cat. A2.7 p. 58 | Gestion appareils | `GET /auth/devices`, `POST /auth/devices/{id}/revoke` | `auth_sessions` ou `devices` | Révocation sessions liées | P1 |
| A-14 | Invitation / première connexion — Cat. A2.7 p. 57–58 | Cycle de vie compte | `POST /users/invitations`, `POST /auth/accept-invitation`, `POST /auth/first-login/complete` | `users`, `invitations` | Lien usage unique, expiration | P1 |
| A-15 | MFA comptes privilégiés — Cat. A2.7 p. 58 ; Cahier p. 58 | MFA | `POST /auth/mfa/enroll`, `verify`, `disable`, recovery codes | `users`, `user_mfa` | Rôles obligatoires configurables ; secret chiffré ; codes de secours usage unique | VALIDÉ |
| A-16 | CORS restrictif, HTTPS, CSRF cohérent — Cat. p. 40 ; NFR-SEC-04 | Durcissement transport | Tous | — | Origines, cookies, préflight | À FAIRE |
| A-17 | Aucun secret dans les logs — Cat. p. 5, p. 40 ; NFR-AUD-01 | Journalisation sûre | Tous | — | Scan logs/tests ; TOTP jamais journalisé | VALIDÉ |

### 2.3 Utilisateurs, rôles, permissions et périmètres

| ID | Exigence et source | Fonctionnalité | Endpoint(s) | Entité/table | Test(s) attendu(s) | Statut |
|---|---|---|---|---|---|---|
| U-01 | Liste et création utilisateurs — Cat. p. 6 | Administration utilisateurs | `GET/POST /users` | `users` | 201, doublon email → 409 | À FAIRE |
| U-02 | Détail et modification — Cat. p. 6 | Fiche utilisateur | `GET/PATCH /users/{userId}` | `users` | 403/404, version, champs autorisés | À FAIRE |
| U-03 | Activation/désactivation + sessions — Cat. p. 6 | Cycle de vie | `POST /users/{id}/activate`, `/deactivate` | `users`, `auth_sessions` | Sessions révoquées à la désactivation | À FAIRE |
| U-04 | Affectation rôle + périmètre — Cat. p. 6 | RBAC contextualisé | `POST /users/{id}/roles` | `user_role_assignments` | Doublon → 409, périmètre invalide → 400/403 | À FAIRE |
| U-05 | Retrait d'affectation — Cat. p. 6 | RBAC contextualisé | `DELETE /users/{id}/roles/{assignmentId}` | `user_role_assignments` | 404/403, audit | À FAIRE |
| U-06 | Rôles : liste, création, détail, modification — Cat. p. 6 | Administration rôles | `GET/POST /roles`, `GET/PATCH /roles/{roleId}` | `roles` | Code unique, rôle système protégé | À FAIRE |
| U-07 | Remplacement des permissions d'un rôle — Cat. p. 6 | Administration permissions | `PUT /roles/{roleId}/permissions` | `role_permissions` | Remplacement atomique, dernier admin protégé | À FAIRE |
| U-08 | Catalogue des permissions — Cat. p. 6 | Référentiel RBAC | `GET /permissions` | `permissions` | Lecture seule, groupement par ressource | À FAIRE |
| U-09 | Multi-rôles + organisation/projet/zone — Cat. p. 5–6 ; Cahier p. 4 ; MLD p. 55 | Périmètres | `/auth/me`, endpoints métier | `user_role_assignments` | Refus hors périmètre | VALIDÉ |
| U-10 | Refus par défaut + ADMIN sans nominatif — Cat. p. 5, p. 41 ; Cahier p. 3 | Autorisation | Tous | — | Tests 403/404 et absence de fuite ; ADMIN strictement technique (V52) | VALIDÉ |
| U-11 | Matrice des profils — Cat. p. 41 ; Cahier p. 3–4, p. 59 | Seed rôles/permissions | — | `roles`, `permissions` | Revue métier signée | VALIDÉ |
| U-12 | Déverrouillage compte — Cat. A2.7 p. 57–58 | Administration compte | `POST /users/{id}/unlock` | `users` | Admin habilité, audit | À FAIRE / P1 |
| U-13 | Délégations d'approbation — Cat. A2.6 p. 57 | Délégation | `/delegations`, `/me/delegations` | `approval_delegations` | Désactivées (`delegations-enabled=false`) → 501 ; P1 | HORS LOT / P1 |

### 2.4 Audit

| ID | Exigence et source | Fonctionnalité | Endpoint(s) | Entité/table | Test(s) attendu(s) | Statut |
|---|---|---|---|---|---|---|
| D-01 | Audit connexions/échecs/déconnexions — Cat. p. 5, p. 40 ; NFR-AUD-01 | Événements auth | — | `audit_events` | Événements créés, sans secret | À FAIRE |
| D-02 | Audit changements rôles/permissions/comptes — Cat. p. 5 ; RG-30 | Événements admin | — | `audit_events` | Avant/après minimisés | À FAIRE |
| D-03 | Journal append-only — Cat. p. 40 ; NFR-AUD-01 | Immutabilité | — | `audit_events` + trigger | UPDATE/DELETE refusés (y compris ADMIN) | VALIDÉ |
| D-04 | Consultation audit — Cat. p. 7 | Recherche audit | `GET /audit`, `GET /audit/{eventId}` | `audit_events` | Filtres, pagination, RBAC ; ADMIN global (`audit:read_all`), DIR par organisation (`audit:read`) | VALIDÉ |
| D-05 | Minimisation des données personnelles — Cat. p. 40 ; NFR-DAT-01 | Audit privacy | — | `audit_events` | Pas de PII inutile, pas de secret | VALIDÉ |

### 2.5 Dépendances du chapitre 1 et éléments hors socle

| ID | Élément | Source | Traitement Module 0 | Statut |
|---|---|---|---|---|
| X-01 | Référentiels géographiques (lecture) | Cat. p. 6 ; Cahier BF-M1-04 | Schéma + lecture minimale nécessaires au périmètre zone | DÉPENDANCE |
| X-02 | Administration/import des référentiels géographiques | Cat. A2.1 p. 53–54 | Non développé dans le socle | HORS LOT / P1 |
| X-03 | Bailleurs et partenaires | Cat. p. 6–7, A2.2 p. 54 ; BF-M1-03 | Non développé dans le socle | HORS LOT / M1 |
| X-04 | Notifications | Cat. p. 7, §12 p. 37 | Non développé dans le socle | HORS LOT / P1 |
| X-05 | Santé technique | Cat. p. 7 | Endpoint minimal + actuator | INCLUS E1 |
| X-06 | Paramètres | Cat. §12 p. 37–38 | Non développé dans le socle | HORS LOT / P1 |
| X-07 | Privacy / HAPDP | Cat. A1.7 p. 52–53 ; NFR-DAT-01 | Non développé ; dépend d'arbitrages juridiques | HORS LOT / P2 |
| X-08 | Supervision / observabilité | Cat. p. 7 ; Cahier p. 53 | Logs structurés + health au socle ; métriques/traces ensuite | PARTIEL |
| X-09 | Modules M1–M10 | Cat. p. 8–40 | Aucun développement avant validation du socle | HORS LOT |

---

## 3. Matrice de permissions indicative

**Avertissement :** le catalogue qualifie lui-même les droits d'« indicatifs » (Cat. p. 2, p. 45). La matrice ci-dessous est une proposition de travail, pas une décision métier. Elle doit être signée par la direction, le responsable S&E, le responsable sécurité et le référent protection des données.

### 3.1 Légende

| Symbole | Sens |
|---|---|
| `✓` | Droit accordé, sous réserve des règles de séparation des tâches. |
| `S` | Droit limité au périmètre organisationnel autorisé. |
| `P` | Droit limité aux projets affectés. |
| `Z` | Droit limité aux zones affectées. |
| `O` | Droit limité à ses propres ressources/sessions. |
| `—` | Refus par défaut. |
| `?` | Arbitrage métier à valider. |

### 3.2 Permissions du socle (Module 0)

| Permission / groupe | ADMIN | DIR | COORD | CP | SE | SUP | AGENT | FIN | BAIL |
|---|---|---|---|---|---|---|---|---|---|
| `user:read` | ✓ | — | — | — | — | — | — | — | — |
| `user:create` | ✓ | — | — | — | — | — | — | — | — |
| `user:update` | ✓ | — | — | — | — | — | — | — | — |
| `user:activate` / `user:deactivate` | ✓ | — | — | — | — | — | — | — | — |
| `user:unlock` | ✓ | — | — | — | — | — | — | — | — |
| `user:assign_role` / `user:revoke_role` | ✓ | — | — | — | — | — | — | — | — |
| `role:read` / `role:create` / `role:update` | ✓ | — | — | — | — | — | — | — | — |
| `role:update_permissions` | ✓ | — | — | — | — | — | — | — | — |
| `permission:read` | ✓ | — | — | — | — | — | — | — | — |
| `audit:read` | ✓ (organisation) | ✓ (organisation) | — | — | — | — | — | — | — |
| `audit:read_all` | ✓ (global) | — | — | — | — | — | — | — | — |
| `reference:read` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `reference:manage` | ✓ | — | — | — | — | — | — | — | — |
| `project:read_metadata` | ✓ | ✓ | S | P | P | P | P | S | — |
| `settings:read` / `settings:update` | ✓ | — | — | — | — | — | — | — | — |
| `notification:read_own` | O | O | O | O | O | O | O | O | O |
| `session:read_own` / `session:revoke_own` | O | O | O | O | O | O | O | O | O |
| `mfa:manage_own` | O | O | O | O | O | O | O | O | O |

**Point clé :** `ADMIN` ne reçoit aucune permission métier du type `beneficiary:read_nominative`, `indicator:read`, `project:read` détaillé ou `document:read`, et **aucune écriture** métier (bénéficiaire, ménage, document). Il ne voit que les métadonnées minimales de projet nécessaires à l'affectation des périmètres (`project:read_metadata`), ce qui est une exception explicitement bornée (arbitrage 1, V52).

### 3.3 Permissions métier prévues (indicatives, hors Module 0)

| Permission / groupe | ADMIN | DIR | COORD | CP | SE | SUP | AGENT | FIN | BAIL |
|---|---|---|---|---|---|---|---|---|---|
| `project:read` | — | ✓ | S | P | P | P | P | P | Partagé |
| `project:manage` | — | — | S | P | — | — | — | — | — |
| `project:approve` | — | ✓ | — | — | — | — | — | — | — |
| `logframe:manage` | — | — | — | P | S | — | — | — | — |
| `indicator:manage` | — | — | — | ? | S | — | — | — | — |
| `target:manage` | — | — | — | P | S | — | — | — | — |
| `form:manage` | — | — | — | — | S | — | — | — | — |
| `submission:create` | — | — | — | — | — | — | O/Z | — | — |
| `submission:validate_n1` | — | — | — | — | — | S/Z | — | — | — |
| `submission:validate_n2` | — | — | — | — | S | — | — | — | — |
| `beneficiary:read_nominative` | — | — | — | — | ? | S/Z | S/Z | — | — |
| `beneficiary:write` | — | — | — | — | — | S/Z | S/Z | — | — |
| `intervention:write` | — | — | — | — | — | S/Z | S/Z | — | — |
| `risk:manage` | — | — | — | P | ? | S/Z | — | — | — |
| `corrective:manage` | — | — | — | P | — | — | — | — | — |
| `document:manage` | — | — | — | P | S | — | O | — | — |
| `evaluation:manage` | — | — | — | — | S | — | — | — | — |
| `report:manage` | — | ✓ (publier) | — | — | S | — | — | — | — |
| `budget:read` | — | ✓ | — | — | — | — | — | S | — |
| `dashboard:read` | — | ✓ | S | P | S | — | — | S | — |
| `share:manage` | — | ✓ | — | P | — | — | — | — | — |
| `delegation:manage` | — | ? | ? | — | — | — | — | — | — |
| `privacy:manage` | — | — | — | — | — | — | — | — | — |

> **Note d'alignement (audit 2026-12-05) :** ce tableau est indicatif (hypothèses de cadrage) et n'a pas valeur de règle validée. Pour M2, les permissions réellement implémentées sont `logframe:read`, `logframe:create`, `logframe:update`, `logframe:validate`, `logframe:publish` (seed `V19`, mapping ADMIN/SE complets, DIR/COORD lecture+publish, CP lecture) — la permission groupée `logframe:manage` de ce tableau n'existe ni en seed ni dans le code. Pour M3, les permissions réellement implémentées sont `indicator:read`, `indicator:create`, `indicator:update`, `indicator:manage_targets`, `indicator:manage_disaggregations`, `indicator:create_realisation`, `indicator:validate_realisation`, `indicator:recalculate`, `indicator:export` (seed `V21`, mapping ADMIN/SE complets, CP/COORD/DIR lecture + `manage_targets` + `export`) — ni la permission groupée `indicator:manage` ni `target:manage` de ce tableau n'existent en seed ni dans le code (`target:manage` correspond en réalité à `indicator:manage_targets`). Pour M4, les permissions réellement implémentées sont `form:read`, `form:create`, `form:update`, `form:validate`, `form:publish`, `submission:read`, `submission:create`, `submission:submit`, `submission:validate_supervisor`, `submission:validate`, `submission:reject`, `submission:correct`, `sync:batch`, `sync:status`, `attachment:upload`, `import:collections` (seed `V23`, mapping ADMIN complet, SE formulaires + `submission:validate`/`reject`, SUP lecture + `validate_supervisor`/`reject`, AGENT `submission:create`/`submit`/`correct` + sync + upload) — la permission groupée `form:manage` et les permissions `submission:validate_n1`/`submission:validate_n2` de ce tableau n'existent ni en seed ni dans le code (niveaux réels : `submission:validate_supervisor` = N1, `submission:validate` = N2).

**Arbitrages (résolus le 2026-12-05) :**
1. `SE` : accès nominatif aux bénéficiaires **selon périmètre** (`beneficiary:read_nominative` pour AGENT/SE/SUP) ; DIR lit sans nominatif, avec masquage backend (M8-V01).
2. `FIN` : agrégats financiers uniquement ; pas de droit nominatif.
3. `DIR` : `audit:read` **limité à son organisation** ; ADMIN conserve `audit:read_all` global.
4. `BAIL` : rôle unique bailleurs/partenaires ; `reference:read` seul, aucun accès projet tant que le partage A1.2 n'est pas défini.
5. Capacités « approbateur / validateur N1-N2 / gestionnaire de partage » : traitées comme **permissions**, avec séparation des tâches.
6. Un `ADMIN` ne peut pas s'auto-attribuer un rôle ni retirer le dernier administrateur (invariants B-07/B-10).

---

## 4. Ambiguïtés, contradictions et décisions

### 4.1 Décisions bloquantes avant E1/E2

| ID | Sujet | Constat et sources | Impact | Proposition | Statut |
|---|---|---|---|---|---|
| B-01 | Modèle d'organisation | Le catalogue mentionne un périmètre « organisation » (p. 5) ; le MLD ne contient aucune table organisation et `utilisateur_role` n'a que `projet_id` (Cahier p. 55). | Impossible de modéliser proprement le périmètre sans choix. | Créer une table `organizations` minimale, avec une organisation par défaut ; pas de multi-tenant exposé. | VALIDÉ |
| B-02 | Représentation des zones | Le catalogue filtre par `regionId`, `departmentId`, `communeId`, `villageId` (p. 4, p. 6) ; le MLD utilise une table `zone_intervention` avec des champs texte (p. 55). | Modèle de périmètre et intégrité des données. | Tables normalisées `regions` → `departments` → `communes` → `villages` ; une affectation porte au plus un niveau géographique. | VALIDÉ |
| B-03 | Ancrage `project_id` | Le Module 0 doit affecter des rôles par projet, mais la table `projects` appartient à M1. | FK impossible ou modèle M1 prématuré. | Créer une table `projects` minimale (`id`, `organization_id`, `code`, `name`, `active`, audit) comme simple ancre de périmètre, sans API métier. | VALIDÉ |
| B-04 | Flux de création de compte | `POST /users` (Cat. p. 6) ne définit pas le mot de passe initial ; l'addendum propose des invitations (p. 57–58). | Schéma, emails, expérience admin, sécurité. | MVP : mot de passe temporaire + `must_change_password=true` ; invitations en P1. | VALIDÉ |
| B-05 | Transport du refresh token | Le catalogue renvoie `refreshToken` dans le JSON (p. 7) ; aucune politique cookie/CSRF n'est fixée. | CSRF, XSS, stockage PWA. | API-first : access token en mémoire, refresh token dans le body, pas de cookie ; CSRF désactivé avec justification documentée. | VALIDÉ |
| B-06 | Algorithme JWT | Le catalogue exige la validation de l'algorithme (p. 5, p. 40) mais ne fixe pas HS256/RS256. | Gestion des clés, rotation, éventuel futur découplage. | RS256 avec paire de clés hors dépôt et `kid` ; rotation documentée. | VALIDÉ |
| B-07 | Permissions administrables ? | Le catalogue n'expose que `GET /permissions` (p. 6) ; `POST /roles` parle de rôle personnalisé « si autorisé ». | Risque d'escalade ou de corruption du RBAC. | Catalogue de permissions en lecture seule, alimenté par migrations ; rôles système protégés. | VALIDÉ |
| B-08 | Statut via `PATCH /users` | `PATCH /users/{userId}` mentionne « statut » (p. 6), alors que les commandes `activate`/`deactivate` existent et que le catalogue interdit les changements d'état par PATCH libre (p. 2). | Contournement du workflow et de l'audit. | `PATCH` ne modifie pas le statut ; seules les commandes dédiées le font. | VALIDÉ |
| B-09 | Accès ADMIN aux métadonnées projet | L'ADMIN doit affecter des rôles par projet mais ne doit pas accéder aux données métier (Cat. p. 41 ; Cahier p. 3). | Blocage fonctionnel de l'écran d'affectation. | Permission bornée `project:read_metadata` (id, code, nom), sans accès aux activités/documents/bénéficiaires. | VALIDÉ |
| B-10 | Dernier administrateur | Aucun document ne protège contre la suppression du dernier droit `role:update_permissions`. | Risque de verrouillage total. | Invariant : impossible de retirer le dernier porteur du droit d'administration des rôles ; test dédié. | VALIDÉ |
| B-11 | MFA dans le socle | Le cahier le dit « recommandé » (p. 58) ; le catalogue le classe en complément A2.7. | Complexité et délai du Module 0. | Modèle et endpoints MFA en P1 après E8, sauf exigence de recette contraire. | VALIDÉ |
| B-12 | Politique 403/404 | Les deux documents laissent le choix (Cat. p. 3, p. 42 ; Cahier p. 51). | Contrats API et tests. | 403 si droit manquant sur ressource connue ; 404 si ressource hors périmètre ou inexistante. | VALIDÉ |
| B-13 | Codes de rôles | Le catalogue utilise `CHEF DE PROJET`, le cahier `CP` ; `BAIL` couvre bailleurs/partenaires. | Seeds, contrats, matrice. | Codes stables : `ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL`. | VALIDÉ |
| B-14 | Package et nom du projet | Le package existant `com.example.S.E_backend` contient des majuscules et un underscore ; le projet s'appelle `S-E-backend`. | Structure de long terme, imports, documentation. | Renommer en `com.ong.se` (ou nom validé) avant E1. | VALIDÉ |

### 4.2 Décisions non bloquantes mais à documenter

| ID | Sujet | Proposition |
|---|---|---|
| N-01 | Complexité du mot de passe | Minimum 12 caractères, pas de composition artificielle, liste de mots de passe compromis, vérification à la création/changement. |
| N-02 | Expiration des jetons | Access 15 min ; refresh 30 jours glissants ; reset 30 min ; invitation 7 jours. Valeurs configurables. |
| N-03 | Révocation après changement/reset | Révoquer toutes les autres sessions ; conserver la session courante après changement volontaire, la révoquer après reset. |
| N-04 | Rétention | Refresh tokens expirés : purge après 90 jours ; login attempts : 90 jours ; audit : durée à valider avec la politique HAPDP. |
| N-05 | Audit du refresh réutilisé | Révoquer toute la famille de tokens et journaliser `AUTH_REFRESH_REUSE_DETECTED`. |
| N-06 | Cache d'autorisation | JWT porte `sub`, `sid`, `authz_version` ; les permissions effectives sont chargées côté serveur avec cache court. Toute modification de rôle/affectation incrémente `authz_version`. |
| N-07 | Emails | Normalisation en minuscules, contrainte `CHECK (email = lower(email))` et unicité. |
| N-08 | Suppression | Aucune suppression physique des utilisateurs ; désactivation. Les rôles système ne sont pas supprimables. |
| N-09 | OpenAPI | Chaque endpoint documente résumé, paramètres, schémas, codes, permissions et exemples. |
| N-10 | Health | `GET /api/v1/health` public minimal ; actuator détaillé réservé au monitoring interne. |

---

## 5. Architecture modulaire proposée

### 5.1 Principes

- **Monolithe modulaire** Spring Boot, package-by-feature, frontières explicites (Cahier p. 54 §10.1).
- Contrôleurs sans règle métier ; DTO en entrée/sortie ; aucune entité JPA exposée (Cat. p. 44).
- Services applicatifs transactionnels ; domaine indépendant de la persistance autant que possible.
- Modules transversaux centralisés : sécurité, erreurs, réponse standard, audit, configuration.
- Dépendances autorisées : `api → application → domain` ; `infrastructure → domain` ; les modules métier peuvent lire les référentiels (`organization`, `reference`, `project`) mais pas l'inverse.
- Pas de cycle : `identity` dépend de `common.audit.AuditPort`, `audit` implémente ce port ; `audit` ne dépend pas des services d'identité.

### 5.2 Arborescence exacte des packages (proposition)

```text
com.ong.se
├── SeBackendApplication.java
├── common
│   ├── api
│   │   ├── ApiResponse.java
│   │   ├── PageResponse.java
│   │   ├── PageMeta.java
│   │   └── PageRequestFactory.java
│   ├── error
│   │   ├── ErrorCode.java
│   │   ├── ApiException.java
│   │   ├── ValidationException.java
│   │   ├── ConflictException.java
│   │   ├── NotFoundException.java
│   │   ├── ForbiddenException.java
│   │   ├── ProblemDetailsFactory.java
│   │   └── GlobalExceptionHandler.java
│   ├── web
│   │   ├── RequestContextFilter.java
│   │   ├── CorrelationId.java
│   │   └── SortWhitelist.java
│   ├── security
│   │   ├── SecurityConfig.java
│   │   ├── JwtProperties.java
│   │   ├── JwtService.java
│   │   ├── JwtAuthenticationConverter.java
│   │   ├── RestAuthenticationEntryPoint.java
│   │   ├── RestAccessDeniedHandler.java
│   │   ├── CurrentActor.java
│   │   ├── PermissionEvaluator.java
│   │   ├── ScopeGuard.java
│   │   ├── RateLimitFilter.java
│   │   └── CorsProperties.java
│   ├── audit
│   │   └── AuditPort.java
│   └── config
│       ├── OpenApiConfig.java
│       ├── JacksonConfig.java
│       ├── ClockConfig.java
│       └── JpaConfig.java
├── identity
│   ├── api
│   │   ├── AuthController.java
│   │   ├── UserController.java
│   │   ├── RoleController.java
│   │   ├── PermissionController.java
│   │   ├── dto
│   │   └── mapper
│   ├── application
│   │   ├── AuthService.java
│   │   ├── TokenService.java
│   │   ├── PasswordService.java
│   │   ├── UserAdminService.java
│   │   ├── RoleService.java
│   │   ├── PermissionService.java
│   │   ├── SessionService.java
│   │   └── AuthorizationService.java
│   ├── domain
│   │   ├── User.java
│   │   ├── Role.java
│   │   ├── Permission.java
│   │   ├── UserRoleAssignment.java
│   │   ├── AuthSession.java
│   │   ├── RefreshToken.java
│   │   ├── PasswordResetToken.java
│   │   ├── LoginAttempt.java
│   │   ├── UserStatus.java
│   │   └── events
│   ├── infrastructure
│   │   ├── persistence
│   │   └── mail
│   └── validation
│       ├── PasswordPolicy.java
│       └── ScopeValidator.java
├── organization
│   ├── domain
│   │   └── Organization.java
│   └── infrastructure
│       └── OrganizationRepository.java
├── reference
│   ├── api
│   │   └── ReferenceController.java
│   ├── application
│   │   └── ReferenceService.java
│   ├── domain
│   │   ├── Region.java
│   │   ├── Department.java
│   │   ├── Commune.java
│   │   └── Village.java
│   └── infrastructure
│       └── persistence
├── project
│   ├── domain
│   │   └── ProjectRef.java
│   └── infrastructure
│       └── ProjectRefRepository.java
└── audit
    ├── api
    │   └── AuditController.java
    ├── application
    │   └── AuditService.java
    ├── domain
    │   └── AuditEvent.java
    └── infrastructure
        └── AuditEventRepository.java
```

### 5.3 Diagramme des composants

```mermaid
flowchart TB
    PWA[Angular PWA] --> API[API REST /api/v1]
    API --> FILTERS[Filtres: requestId, CORS, rate limit]
    FILTERS --> SEC[Spring Security / JWT]
    SEC --> CTRL[Contrôleurs REST + DTO]
    CTRL --> APP[Services applicatifs]
    APP --> DOM[Domaine]
    APP --> AUDIT[Module audit]
    APP --> MAIL[SMTP / notifications]
    APP --> RATE[Rate limiter]
    DOM --> REPO[Repositories]
    AUDIT --> DB[(PostgreSQL)]
    REPO --> DB
    REF[Module référentiels] --> DB
    APP --> REF
```

### 5.4 Règles de conception

- Les contrôleurs valident la forme via Jakarta Validation et délèguent au service ; ils ne décident jamais d'un droit métier.
- Les services vérifient systématiquement le droit **et** le périmètre ; le filtre de sécurité seul ne suffit pas.
- Les DTO de sortie ne contiennent jamais `password_hash`, `token_hash`, secret MFA ou champ interne.
- Les erreurs d'authentification ne distinguent pas « email inconnu » et « mot de passe incorrect ».
- Les transactions d'écriture utilisent `@Transactional` et, pour les jetons, un verrouillage pessimiste ou une mise à jour conditionnelle atomique.
- Les événements d'audit sont écrits dans la même transaction métier lorsque la cohérence l'exige, sinon via un mécanisme fiable documenté.

---

## 6. Modèle de données initial

### 6.1 Diagramme entité-association

```mermaid
erDiagram
    ORGANIZATIONS ||--o{ USERS : contient
    ORGANIZATIONS ||--o{ PROJECTS : possede
    ORGANIZATIONS ||--o{ USER_ROLE_ASSIGNMENTS : perimetre
    USERS ||--o{ USER_ROLE_ASSIGNMENTS : recoit
    ROLES ||--o{ USER_ROLE_ASSIGNMENTS : attribue
    ROLES ||--o{ ROLE_PERMISSIONS : accorde
    PERMISSIONS ||--o{ ROLE_PERMISSIONS : inclus
    PROJECTS ||--o{ USER_ROLE_ASSIGNMENTS : perimetre
    REGIONS ||--o{ DEPARTMENTS : contient
    DEPARTMENTS ||--o{ COMMUNES : contient
    COMMUNES ||--o{ VILLAGES : contient
    REGIONS ||--o{ USER_ROLE_ASSIGNMENTS : perimetre
    DEPARTMENTS ||--o{ USER_ROLE_ASSIGNMENTS : perimetre
    COMMUNES ||--o{ USER_ROLE_ASSIGNMENTS : perimetre
    VILLAGES ||--o{ USER_ROLE_ASSIGNMENTS : perimetre
    USERS ||--o{ AUTH_SESSIONS : ouvre
    AUTH_SESSIONS ||--o{ REFRESH_TOKENS : contient
    USERS ||--o{ PASSWORD_RESET_TOKENS : demande
    USERS ||--o{ LOGIN_ATTEMPTS : genere
    USERS ||--o{ AUDIT_EVENTS : agit
```

> `AUDIT_EVENTS.actor_id` est une référence logique, volontairement sans clé étrangère bloquante, afin de préserver l'historique même en cas de purge future. Aucune suppression physique d'utilisateur n'est prévue.

### 6.2 Tables et contraintes principales

| Table | Colonnes clés | Contraintes / index |
|---|---|---|
| `organizations` | `id UUID`, `code`, `name`, `active`, `created_at`, `updated_at`, `version` | `code` unique ; `active` par défaut `true`. |
| `regions` | `id`, `code`, `name`, `active`, `version` | `code` unique. |
| `departments` | `id`, `region_id`, `code`, `name`, `active`, `version` | FK `region_id` ; unique `(region_id, code)`. |
| `communes` | `id`, `department_id`, `code`, `name`, `active`, `version` | FK `department_id` ; unique `(department_id, code)`. |
| `villages` | `id`, `commune_id`, `code`, `name`, `active`, `version` | FK `commune_id` ; unique `(commune_id, code)`. |
| `projects` | `id`, `organization_id`, `code`, `name`, `active`, `created_at`, `updated_at`, `version` | FK organisation ; unique `(organization_id, code)`. Table d'ancrage seulement ; M1 l'enrichira. |
| `users` | `id`, `organization_id`, `email`, `first_name`, `last_name`, `phone`, `password_hash`, `active`, `locked_until`, `failed_login_attempts`, `must_change_password`, `password_changed_at`, `last_login_at`, `authz_version`, `created_at`, `updated_at`, `created_by`, `version` | `email` unique et `CHECK (email = lower(email))` ; FK organisation ; index `(active)`, `(locked_until)`. |
| `roles` | `id`, `code`, `name`, `description`, `system`, `created_at`, `updated_at`, `version` | `code` unique ; `system=true` protégé. |
| `permissions` | `id`, `code`, `resource`, `action`, `description`, `created_at` | `code` unique ; `(resource, action)` unique. |
| `role_permissions` | `role_id`, `permission_id` | PK composite ; FK `ON DELETE CASCADE` côté rôle ? À éviter : suppression de rôle interdite. |
| `user_role_assignments` | `id`, `user_id`, `role_id`, `organization_id`, `project_id`, `region_id`, `department_id`, `commune_id`, `village_id`, `assigned_by`, `assigned_at`, `version` | FKs ; `CHECK (num_nonnulls(region_id, department_id, commune_id, village_id) <= 1)` ; unicité `(user_id, role_id, organization_id, project_id, region_id, department_id, commune_id, village_id) NULLS NOT DISTINCT` ; index `user_id`, `role_id`, `project_id`. |
| `auth_sessions` | `id`, `user_id`, `device_id`, `ip`, `user_agent`, `created_at`, `last_seen_at`, `expires_at`, `revoked_at`, `revoked_reason`, `version` | FK user ; index `(user_id, revoked_at)`. |
| `refresh_tokens` | `id`, `session_id`, `user_id`, `token_hash`, `family_id`, `expires_at`, `used_at`, `revoked_at`, `replaced_by_id`, `created_at`, `version` | `token_hash` unique (`CHAR(64)`) ; FK session/user ; index `family_id`, `user_id`. |
| `password_reset_tokens` | `id`, `user_id`, `token_hash`, `expires_at`, `used_at`, `requested_ip`, `created_at` | `token_hash` unique ; index `user_id`. |
| `login_attempts` | `id`, `user_id` nullable, `identifier_hash`, `ip`, `user_agent`, `successful`, `failure_reason`, `occurred_at` | Index `(identifier_hash, occurred_at)`, `(occurred_at)` ; aucune donnée nominative en clair si possible. |
| `audit_events` | `id`, `occurred_at`, `request_id`, `correlation_id`, `actor_id` nullable, `actor_type`, `action`, `entity_type`, `entity_id`, `outcome`, `reason`, `before_data`, `after_data`, `ip`, `user_agent`, `error_code` | Index `(occurred_at)`, `(actor_id)`, `(entity_type, entity_id)`, `(action)` ; trigger interdisant UPDATE/DELETE. |

### 6.3 Choix de modélisation validés

- **Hachage des refresh tokens :** SHA-256 d'un jeton opaque de 256 bits. Argon2 n'apporte pas de gain significatif pour un secret aléatoire à forte entropie et complique la recherche. `token_hash` unique permet la recherche en O(1). `HYPOTHÈSE` à confirmer par la revue sécurité.
- **Rotation :** un refresh token ne peut être utilisé qu'une fois ; son utilisation crée un nouveau token dans la même `family_id` et marque l'ancien `used_at`/`replaced_by_id`. La réutilisation d'un token déjà utilisé révoque toute la famille.
- **Sessions :** une session représente un appareil/contexte de connexion ; plusieurs refresh tokens peuvent appartenir à une session. Cette table permet `GET /auth/sessions` en P1 sans refonte.
- **Périmètre :** une affectation peut être organisationnelle (projet null), projet (zone null) ou projet + une zone. Le contrôle effectif combine le rôle, l'organisation, le projet et la zone.
- **Versionnement :** `version` sur les agrégats modifiables ; les jetons utilisent une mise à jour conditionnelle (`used_at IS NULL`) plutôt qu'un verrou applicatif seul.
- **Suppression :** désactivation/archivage uniquement. Aucun `DELETE` physique sur utilisateurs, rôles, référentiels ou audit.

---

## 7. Plan des migrations Flyway

**Principe :** toutes les évolutions passent par `src/main/resources/db/migration` ; `spring.jpa.hibernate.ddl-auto=validate` ; aucune migration appliquée n'est réécrite. PostgreSQL cible proposé : 16+ (fonctionnalité `NULLS NOT DISTINCT`), testé sur PostgreSQL 18 local et via Testcontainers.

| Ordre | Fichier proposé | Contenu | Dépend de |
|---|---|---|---|
| V1 | `V1__create_organizations.sql` | Table `organizations`, contraintes, index. | — |
| V2 | `V2__create_reference_geography.sql` | `regions`, `departments`, `communes`, `villages`, FKs et unicités. | V1 |
| V3 | `V3__create_projects_scope_anchor.sql` | Table `projects` minimale (ancre de périmètre), FK organisation. | V1 |
| V4 | `V4__create_users.sql` | Table `users`, email normalisé, statut technique, index. | V1 |
| V5 | `V5__create_roles_permissions.sql` | `roles`, `permissions`, `role_permissions`, unicités. | — |
| V6 | `V6__create_user_role_assignments.sql` | Table d'affectation contextualisée, contraintes de zone et unicité. | V1–V5 |
| V7 | `V7__create_auth_sessions_refresh_tokens.sql` | `auth_sessions`, `refresh_tokens`, index et FKs. | V4 |
| V8 | `V8__create_password_reset_tokens.sql` | Jetons de réinitialisation, index. | V4 |
| V9 | `V9__create_login_attempts.sql` | Tentatives de connexion, index de recherche. | V4 |
| V10 | `V10__create_audit_events.sql` | Journal d'audit, index. | — |
| V11 | `V11__create_audit_immutability.sql` | Trigger/function interdisant UPDATE/DELETE sur `audit_events`. | V10 |
| V12 | `V12__seed_permissions.sql` | Catalogue initial des permissions du socle (lecture seule). | V5 |
| V13 | `V13__seed_system_roles.sql` | Rôles système `ADMIN`, `DIR`, `COORD`, `CP`, `SE`, `SUP`, `AGENT`, `FIN`, `BAIL` + matrice minimale à valider. | V5, V12 |
| V14 | `V14__create_indexes_and_constraints.sql` | Index complémentaires, contraintes de cohérence, si non inclus dans les tables. | V1–V13 |

> **État réel au 2026-12-05 :** le plan V1–V14 ci-dessus est le plan initial. Les migrations ont depuis évolué par ajouts successifs jusqu'à **V52** (`V52__module0_arbitrations_scope.sql`), qui applique les 8 arbitrages de finalisation (whitelist ADMIN, `audit:read_all`, `audit:read` DIR, retrait des droits projet BAIL, `audit_events.organization_id` + backfill + index). Aucune migration appliquée n'a été réécrite.

**Données de référence :**
- Les permissions et rôles système sont des données de référence versionnées. Toute évolution ultérieure passe par une nouvelle migration (pas de modification de V12/V13).
- L'organisation par défaut et le premier compte ADMIN ne doivent pas être insérés en clair dans une migration partagée. Prévoir une commande de bootstrap documentée (variables d'environnement, exécution unique, mot de passe temporaire, audit).
- Les référentiels géographiques réels (régions/départements/communes/villages du Niger) seront importés par un lot dédié ou un script d'import, pas codés en dur.

**Tests de migration :**
1. Base vide → `flyway migrate` jusqu'à la dernière version.
2. Base vide → migrate jusqu'à V12, puis migrate jusqu'à V14 (scénario de mise à niveau).
3. Vérification `hibernate.ddl-auto=validate` sur la base migrée.
4. Test des contraintes : email dupliqué, affectation dupliquée, zone multiple, token dupliqué, UPDATE/DELETE audit refusé.
5. Test de restauration : `pg_dump` avant migration, `pg_restore` sur base de test, vérification de l'application.

**Sauvegarde / rollback :**
- Sauvegarde préalable obligatoire : `pg_dump --format=custom --file=backup.dump <db>`.
- Restauration : `pg_restore --clean --if-exists --dbname=<db> backup.dump`.
- Flyway Community ne fournit pas de rollback SQL automatique garanti. En cas d'erreur : restaurer la sauvegarde ou appliquer une migration corrective forward-only. Ne jamais prétendre qu'un rollback automatique est disponible.
- Les secrets de connexion ne sont jamais committés ; utiliser des variables d'environnement ou un gestionnaire de secrets.

---

## 8. Plan de développement par incréments

| Lot | Objectif | Livrables principaux | Critères d'acceptation | Dépendances |
|---|---|---|---|---|
| E0 | Cadrage | Ce document, `SUIVI_AVANCEMENT.md`, ADR, matrices, décisions | Documents relus ; décisions bloquantes validées ; aucun code métier. | — |
| E1 | Socle technique | POM nettoyé (driver PostgreSQL, Testcontainers, Argon2/BouncyCastle, mail), configuration par profils, Flyway, enveloppe/erreurs, `requestId`, OpenAPI, sécurité de base, health, Testcontainers | `mvn verify` vert avec PostgreSQL ; application démarre ; `/api/v1/health` 200 ; OpenAPI accessible ; erreurs RFC 9457 ; V1 appliquée. | E0 |
| E2 | Modèle identité | Migrations V1–V14, entités, repositories, contraintes, seed permissions/rôles, bootstrap admin | Migration base vide et mise à niveau ; `ddl-auto=validate` ; tests de contraintes ; aucun endpoint métier. | E1 |
| E3 | Login / JWT / refresh | `POST /auth/login`, `POST /auth/refresh`, JWT RS256, refresh rotatif, rate limit, verrouillage, audit auth | Rotation atomique, réutilisation détectée, expiration, 401/429, audit, tests. | E2 |
| E4 | Cycle de vie session/mot de passe | `logout`, `forgot-password`, `reset-password`, `change-password`, `me`, sessions courantes, `PATCH /auth/me` si validé | Réponses neutres, jetons usage unique, révocation, tests. | E3 |
| E5 | RBAC + périmètres | `PermissionEvaluator`, `ScopeGuard`, method security, refus par défaut, cache `authz_version`, anti-IDOR | 401/403/404, tests de périmètre organisation/projet/zone, ADMIN sans nominatif. | E2, E3 |
| E6 | Administration | Endpoints users/roles/permissions/affectations, activate/deactivate/unlock, protections système | CRUD, conflits, dernier admin, rôles système, audit, OpenAPI, tests. | E5 |
| E7 | Audit | `GET /audit`, `GET /audit/{eventId}`, filtres, trigger append-only, minimisation | Journal immuable, RBAC, pagination, absence de secrets, tests. | E2, E6 |
| E8 | Durcissement et recette | OWASP ASVS/API Top 10, CORS/CSRF, scan secrets, couverture, sauvegarde/restauration, performance smoke, documentation | Tous les critères de recette du Module 0 ; aucun endpoint sans test/OpenAPI ; `SUIVI` à jour. | E3–E7 |
| E9 (P1) | Compléments de sécurité | Invitations/première connexion, appareils, MFA, délégations, éventuelle gestion avancée des sessions | Décisions validées ; tests dédiés ; hors recette initiale du socle. | E8 |

**Justification de l'ajout E9 :** l'addendum du catalogue (p. 57–58) ajoute des fonctions P1 qui ne sont pas nécessaires au premier flux de bout en bout. Les intégrer à E8 rendrait le lot de durcissement trop large. Elles restent planifiées et ne sont pas oubliées.

---

## 9. Stratégie de tests

- **Unitaires :** politique de mot de passe, génération/hachage des jetons, résolution des permissions, évaluation des périmètres, mapping des erreurs, pagination/tri.
- **Intégration PostgreSQL :** Testcontainers, migrations Flyway, contraintes, repositories, transactions, verrouillage optimiste.
- **API :** MockMvc, contrats JSON, codes HTTP, enveloppe, RFC 9457, pagination, validation.
- **Sécurité :** 401 sans token ; 403/404 selon politique ; anti-IDOR/BOLA ; ADMIN sans accès nominatif ; rotation/réutilisation/expiration/révocation des refresh tokens ; rate limit ; verrouillage/déverrouillage.
- **Audit :** événements attendus, absence de secrets, immutabilité, corrélation `requestId`.
- **Migrations :** base vide, mise à niveau, restauration.
- **Non-régression :** chaque correction de sécurité ajoute un test.
- **Recette :** aucun endpoint déclaré terminé sans test + documentation OpenAPI + mise à jour du suivi.

---

## 10. Risques et dépendances

| Risque | Impact | Mitigation |
|---|---|---|
| Modèle d'organisation/périmètre (validé le 2026-11-30) | Refonte du schéma et de l'autorisation si l'usage révèle un écart | Décisions B-01/B-02/B-03 figées avant E2. |
| Matrice de permissions non signée | Seeds à refaire, tests instables | Valider une matrice provisoire et versionner les changements. |
| Absence de fournisseur email | Reset/invitation non testables en réel | Définir SMTP ou boîte d'envoi de développement ; ne jamais logger le jeton. |
| MFA repoussé | Écart possible avec exigence de recette | Décision explicite B-11 ; documenter le risque accepté. |
| Multi-tenant non tranché | Schéma à reprendre | Ne pas exposer de multi-tenant ; garder `organization_id` comme Frontière. |
| PostgreSQL 18 local vs version cible | Différences de comportement | Fixer la version cible et l'utiliser dans Testcontainers. |
| Absence de dépôt Git initialisé | Pas de commits ni de traçabilité | Initialiser Git avant E1 (décision technique réversible). |
| Dépendances Spring Boot 4.2.0 / Springdoc 3.2.1 | Incompatibilité runtime | Vérifier au démarrage E1 ; test de contexte et OpenAPI. |
| Composants existants inutilisés (GraphQL codegen) | Bruit de build, dette | Proposer leur retrait en E1, avec validation. |

---

## 11. Fichiers prévus pour E1

Sous réserve de validation :

- `pom.xml` : ajout du driver PostgreSQL, Testcontainers, BouncyCastle/Argon2, Spring Mail, éventuel rate limiter ; retrait du plugin GraphQL codegen s'il est confirmé inutilisé ; conservation de Spring Boot 4.2.0 ou passage à une version validée.
- `src/main/resources/application.yml` et profils `application-local.yml`, `application-test.yml`.
- `src/main/resources/db/migration/V1__create_organizations.sql` (première migration).
- `src/main/java/.../common/**` : réponses, erreurs, filtres, configuration OpenAPI, horloge.
- `src/main/java/.../common/security/**` : chaîne de sécurité de base, entry point/access denied RFC 9457.
- `src/main/java/.../health/HealthController.java`.
- `src/test/java/.../support/PostgresTestContainer.java`.
- `.env.example` (sans secret réel), mise à jour de `.gitignore`.
- `docs/adr/*.md` (déjà créés en E0, à passer de « Proposé » à « Accepté » après validation).

---

## 12. Décisions validées avant E1 (2026-11-30)

**Toutes les propositions ci-dessous ont été acceptées le 2026-11-30.** Elles ne bloquent plus E1/E2 ; le détail est conservé comme référence d'arbitrage.

1. **B-01/B-02/B-03 — Périmètres :** créer `organizations`, les référentiels géographiques normalisés et une table `projects` minimale comme ancre de périmètre ?
2. **B-04 — Création de compte :** mot de passe temporaire + changement obligatoire pour le MVP, invitations en P1 ?
3. **B-05 — Refresh token :** transport dans le body (API-first, pas de cookie) avec CSRF désactivé et justification, ou cookie `HttpOnly` + CSRF ?
4. **B-06 — JWT :** RS256 avec clés hors dépôt, ou HS256 pour simplifier le premier déploiement ?
5. **B-07/B-08 — RBAC :** permissions en lecture seule seedées, rôles système protégés, statut utilisateur uniquement via commandes ?
6. **B-09 — ADMIN :** autoriser `project:read_metadata` borné pour les affectations, sans accès métier ?
7. **B-11 — MFA :** reporter en P1 après E8, ou l'inclure dans le socle ?
8. **B-13/B-14 — Nommage :** codes de rôles `ADMIN/DIR/COORD/CP/SE/SUP/AGENT/FIN/BAIL` et package `com.ong.se` ?

---

## 13. État de livraison du socle (2026-12-05)

Cette section décrit le **comportement implémenté et testé**. Les 8 arbitrages de finalisation sont appliqués (V52) et couverts par la suite complète.

| Élément | État | Preuve / limite |
|---|---|---|
| A-12 — sessions listables/révocables | **Livré** | `GET /auth/sessions`, `DELETE /auth/sessions/{id}`, `POST /auth/sessions/revoke-others`, `revoke-all` protégé par `session:revoke_own`. |
| Révocation immédiate des access tokens | **Livré** | Contrôle `sid` (owner + non révoquée + non expirée) à chaque requête ; logout exempté pour rester idempotent. ADR-0026. |
| A-13 — appareils reconnus | **Non livré** | `device_id` existe dans `auth_sessions` mais aucun endpoint `/auth/devices` n'est exposé. |
| A-15 — MFA comptes privilégiés | **Livré** | `enroll/verify/disable/status` sous `mfa:manage_own`, rate limit 5/5 min ; secret TOTP **chiffré** (AES-GCM, clé hors base) ; 8 codes de secours hachés à usage unique. |
| B-04 — `must_change_password` | **Livré** | 403 `PASSWORD_CHANGE_REQUIRED` sur routes métier/administration ; `change-password`, `logout`, `me` autorisés ; flag remis à `false` + cache invalidé. |
| B-09 — ADMIN sans accès métier | **Livré** | V52 : ADMIN strictement technique (whitelist 34 permissions), `project:read_metadata` seul accès projet ; masquage M8-V01 sans `read_nominative`. |
| Audit par organisation | **Livré** | ADMIN `audit:read_all` global ; DIR `audit:read` limité à son organisation (`audit_events.organization_id`) ; événements immuables. |
| Secrets de production | **Livré** | `DB_PASSWORD` sans défaut ; `ProductionSecretValidator` refuse `prod` si secret absent/dangereux ; clé TOTP obligatoire. |
| BAIL / délégations | **Livré (périmètre)** | BAIL `reference:read` seul, aucun accès projet ; délégations désactivées → 501 (P1). |
| Matrice de permissions | **Documentée et validée** | `docs/recette/E8_MATRICE_PERMISSIONS.md` (état réel V52 + preuves de tests). |

Suite complète `.\mvnw.cmd -B verify` : **301 tests, 0 échec, BUILD SUCCESS**. Détail des arbitrages : ADR-0026 §5–§9 et « Arbitrages résolus ».
