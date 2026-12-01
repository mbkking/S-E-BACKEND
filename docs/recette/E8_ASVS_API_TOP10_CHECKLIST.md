<!-- Document E8_ASVS_API_TOP10_CHECKLIST.md du projet S&E. -->
# E8 — Checklist ciblée ASVS / API Security Top 10 (Module 0)

> **Statut** : EN_COURS — livrable de durcissement E8.
> **Date** : 2026-12-01
> **Périmètre** : Module 0 — Socle (chap. 0 conventions + chap. 1 auth/RBAC/admin/audit), endpoints exposés en E0–E7 + lecture référentiels géographiques.
> **Méthode** : revue statique ciblée du code/config/tests + résultats `mvnw verify` (dernier passage complet connu : 184 tests, 0 échec au commit `2ea9b60`; 5 tests référentiels ajoutés ensuite, compilation OK). Les contrôles marqués **À EXÉCUTER** nécessitent un environnement/outil externe ou une décision.
> **Références** : `docs/cadrage/MODULE_0_CADRAGE.md` §8–§10, ADR-0001…0014, N-01…N-09, `SUIVI_AVANCEMENT.md` §9.

## Légende

| Statut | Signification |
|---|---|
| OK | Contrôle vérifié par code/test/config dans le périmètre actuel. |
| PARTIEL | Contrôle partiellement couvert ; résidu documenté. |
| À EXÉCUTER | Contrôle prévu, non exécutable localement ou nécessitant outil/environnement. |
| À VALIDER | Décision produit/sécurité à arbitrer. |
| N/A | Hors périmètre Module 0. |

## 1. OWASP ASVS (ciblage v4.x — contrôles pertinents socle)

| ID ASVS | Contrôle ciblé | Statut | Preuve / implémentation | Gap / action |
|---|---|---:|---|---|
| V1.2.1 | AuthZ serveur sur endpoints sensibles | OK | `SecurityConfig` deny-by-default ; `@PreAuthorize` sur admin/audit/référentiels ; `AccessPolicy` ABAC. Tests : `AdminUserIntegrationTest`, `RbacIntegrationTest`, `AuditIntegrationTest`, `ReferentialIntegrationTest`. | Étendre la matrice métier/sécurité formelle (E8 restant). |
| V1.4.1 | Contrôle d'accès basé sur permissions | OK | RBAC permissions `resource:action` (V12/V13), authorities Spring, refus 403/404 B-12. | Vérifier couverture OpenAPI/permission sur tout nouvel endpoint (N-09). |
| V2.1.1 / V2.1.7 | Mots de passe robustes, pas de secrets par défaut | PARTIEL | Argon2id (`PasswordPolicy`), mot de passe temporaire généré serveur B-04. `.env.example` contient placeholders ; aucun secret applicatif hardcodé détecté par scan basique. | HIBP/en ligne non exécuté (À VALIDER). Scan secrets outillé CI à ajouter. |
| V2.2.1 | Anti-automatisation / throttling auth | OK | `LoginRateLimiter`/`LoginAttemptService`, lockout progressif, réponse neutre reset. Tests auth/rate-limit. | Vérifier seuils en recette sécurité/perf smoke. |
| V2.5.x | Récupération mot de passe sécurisée | OK | Token opaque hashé, TTL, usage unique, neutre, révocation sessions. `PasswordResetIntegrationTest`. | Valider templates mail et exposition en environnement réel. |
| V2.7.x | Gestion sessions/tokens | PARTIEL | JWT court, refresh opaque rotatif/révocable, sessions persistées, `authzVersion` invalidation. | Access token reste valide jusqu'à TTL après révocation/logout (risque accepté §9). À VALIDER politique TTL/révocation forte. |
| V2.8.x | Authentifiant multi-facteur | N/A | MFA hors lot E9/B-11. | P1. |
| V3.5.3 | CSRF adapté aux API stateless | OK | `SessionCreationPolicy.STATELESS`, CSRF désactivé, auth Bearer. CORS restrictif configurable. `SecurityConfigIntegrationTest`. | Revoir si cookies de session introduits plus tard. |
| V4.1.1 | Point d'application d'accès central | OK | Spring Security filter chain + `@PreAuthorize` + `AccessPolicy`. | — |
| V4.1.3 | Principe moindre privilège | OK | Rôles système seedés, permissions minimales BAIL sans `reference:read` avant arbitrage (BAIL sans `project:read_metadata` déjà noté). | Confirmer matrice métier/sécurité. |
| V4.2.1 | Contrôles d'accès aux ressources par objet | PARTIEL | B-12 404 hors périmètre, `PerimeterScopeGuard`. | Couverture complète à confirmer sur futures ressources métier. |
| V5.1.x | Validation entrée | OK | Jakarta Validation, DTO request records, `@Validated`, ProblemDetail 400 `VALIDATION_ERROR`. | Maintenir tests négatifs par endpoint. |
| V5.3.x | Encodage sortie / injection | PARTIEL | JPA paramétré/Spring Data ; pas de SQL concaténé observé. JSON via Jackson. | Ajouter SAST/spotbugs/find-sec-bugs si CI retenue. |
| V7.1.x / V7.2.x | Journalisation sécurité | OK | Audit append-only, MANDATORY/REQUIRES_NEW, correlation/requestId, événements auth/admin. V11 trigger immutabilité. | Rétention/archivage/périmètre lecture audit À VALIDER. |
| V8.3.x | Données sensibles non exposées | PARTIEL | Pas de hash/token/secret en DTO. `AuditEventView` minimise D-05. Logs masquent données sensibles. | Revue D-05 complète et masquage logs à confirmer en recette. |
| V9.1.x | Communication TLS | À EXÉCUTER | Hors config locale. | Vérifier TLS/HSTS/proxy headers en environnement déployé. |
| V14.x | Configuration | PARTIEL | Actuator health/info exposés, autres par défaut non exposés. CORS par env. | Vérifier headers sécurité, management exposure, profils prod. |

## 2. OWASP API Security Top 10 (2023) — ciblage

| API Top 10 | Risque | Statut | Preuve / contrôle | Gap / action |
|---|---|---:|---|---|
| API1:2023 BOLA | Accès objet hors périmètre | PARTIEL | IDs UUID, `@PreAuthorize` + `AccessPolicy`, 404 hors périmètre B-12. Tests RBAC/scope. | Ajouter tests BOLA systématiques par ressource nouvelle. |
| API2:2023 Broken Authentication | Auth faible/session | OK/PARTIEL | JWT court, refresh rotatif hashé, Argon2id, rate limit, lockout, reset neutre. | Résidu TTL access token post-révocation ; MFA hors lot. |
| API3:2023 BOPLA | Exposition/modification propriétés | OK | DTO request/response dédiés, pas de binding entité direct exposé. PATCH profil n'accepte pas `active`. | Maintenir revue DTO sur nouveaux endpoints. |
| API4:2023 Unrestricted Resource Consumption | Absence limites | PARTIEL | Pagination bornée (`PageRequestFactory`), rate limit login/forgot. | Pas de rate limit global/API gateway ; perf smoke à exécuter. |
| API5:2023 BFLA | Fonctions admin accessibles | OK | Permissions fines admin/audit, deny-by-default, tests 401/403. | Revue matrice permissions avant clôture. |
| API6:2023 Unrestricted Access to Sensitive Business Flows | Flux métier abusables | PARTIEL | Reset/login protégés par throttling ; pas de flux métier avancé Module 0. | Revoir lors P1/P2. |
| API7:2023 SSRF | Requêtes serveur forgées | N/A | Pas de fetch URL utilisateur dans endpoints Module 0. | Réévaluer si import/export/webhook ajoutés. |
| API8:2023 Security Misconfiguration | CORS/headers/actuator/debug | PARTIEL | CORS explicite, CSRF stateless, ProblemDetail, secrets non loggés. | Vérifier headers prod (HSTS, CSP si UI), désactiver Swagger en prod si requis, scan dépendances. |
| API9:2023 Improper Inventory Management | Endpoints non inventoriés/documentés | OK/PARTIEL | OpenAPI SpringDoc, N-09, inventaire E8. | Générer/exporter snapshot OpenAPI en CI/recette. |
| API10:2023 Unsafe Consumption of APIs | APIs tierces | N/A/PARTIEL | Mail sender abstrait ; pas d'appel API tiers métier. | Revue lors intégrations externes. |

## 3. Contrôles E8 cadrage §8

| Contrôle cadrage | Statut | Preuve | Action restante |
|---|---:|---|---|
| Revue OWASP ASVS ciblée | PARTIEL | Ce document. | Valider avec sécurité/métier, fermer gaps prioritaires. |
| Revue OWASP API Security Top 10 | PARTIEL | Ce document. | Idem. |
| CORS / CSRF / configuration sécurité | OK/PARTIEL | `SecurityConfig`, `SecurityConfigIntegrationTest`, `application.yml`. | Recette environnement déployé. |
| Scan secrets/config | PARTIEL | Scan basique `rg`/revue `.env.example`, aucun secret applicatif commité détecté. `.env.example` placeholder. | Outiller gitleaks/trufflehog en CI. |
| Couverture tests / rapport | PARTIEL | JaCoCo branch `pom.xml` + `target/site/jacoco/index.html` après verify. 189 tests attendus localement après ajout référentiels. | Exécuter verify complet stable, définir seuil CI. |
| Sauvegarde/restauration PostgreSQL | À EXÉCUTER | Procédure non exécutée dans cet environnement. | Produire runbook + preuve de restauration. |
| Performance smoke | À EXÉCUTER | Non exécuté. | Smoke auth/admin/audit/référentiels, p95/p99/erreurs. |
| Documentation exploitation/sécurité | PARTIEL | README, SUIVI, ADR, recette, ce checklist. | Ajouter runbook backup/restore, matrice permissions validée. |

## 4. Findings / gaps prioritaires

| Priorité | Gap | Impact | Recommandation |
|---|---|---|---|
| P1 | Scan dépendances CVE non exécuté | Vulnérabilités transitives non détectées | Ajouter OWASP Dependency-Check ou GitHub Dependabot/CI avant release. |
| P1 | Verify complet instable/hang observé en environnement local | Confiance CI incomplète | Diagnostiquer test bloquant (RoleAssignment/PerimeterScopeGuard/suite), ajouter timeouts fork/CI. |
| P1 | Backup/restore PostgreSQL non prouvé | Risque exploitation | Runbook `pg_dump`/`pg_restore`, test restauration sur base vierge, RPO/RTO à définir. |
| P2 | Access token valide jusqu'à TTL après révocation | Fenêtre de session révoquée | Déjà documenté ; arbitrer révocation forte/version token si requis. |
| P2 | HIBP / politique mots de passe compromis non branchée | Mots de passe compromis possibles | Décision produit/sécu ; intégrer si accepté. |
| P2 | Rate limit global absent | Risque DoS applicatif | Ajouter limite au gateway/WAF ou filtre applicatif. |
| P3 | Rétention/archivage audit non formalisée | Conformité/exploitation | ADR/politique rétention, purge/archivage hors trigger append-only. |

## 5. Résumé exécution

- Contrôles OK : RBAC serveur, deny-by-default, DTO anti-BOPLA, CSRF stateless, audit append-only, validation entrée, pagination bornée, throttling auth.
- Contrôles partiels : révocation forte access token, scan dépendances/secrets outillé, config prod headers/TLS, BOLA systématique futures ressources, rétention audit.
- Contrôles à exécuter : verify complet stable, scan CVE dépendances, backup/restore réel, perf smoke, recette déployée.
