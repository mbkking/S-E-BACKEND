<!-- Document README.md du projet S&E. -->
# Architecture Decision Records (ADR)

Décisions structurantes du Module 0 — Socle. Format court : contexte, décision, conséquences, alternatives.

**Tous les ADR sont au statut « Accepté »** depuis la validation des décisions bloquantes le 2026-11-30 (voir `docs/cadrage/MODULE_0_CADRAGE.md` §4 et §12). Toute remise en cause ultérieure passe par un nouvel ADR de supersession.

| ADR | Sujet | Statut | Décisions liées |
|---|---|---|---|
| [ADR-0001](ADR-0001-monolithe-modulaire.md) | Monolithe modulaire par fonctionnalité | Accepté | — |
| [ADR-0002](ADR-0002-flyway-migrations.md) | Flyway comme unique mécanisme de migration | Accepté | — |
| [ADR-0003](ADR-0003-modele-perimetres.md) | Périmètres organisation / projet / zone | Accepté | B-01, B-02, B-03, B-09 |
| [ADR-0004](ADR-0004-jetons-et-sessions.md) | JWT RS256 + refresh opaque rotatif | Accepté | B-05, B-06, N-02, N-03, N-05 |
| [ADR-0005](ADR-0005-hachage-mots-de-passe.md) | Argon2id pour les mots de passe | Accepté | A-09 |
| [ADR-0006](ADR-0006-contrat-api-erreurs.md) | Enveloppe API, pagination, RFC 9457 | Accepté | C-02, C-09, C-11, B-12 |
| [ADR-0007](ADR-0007-audit-append-only.md) | Journal d'audit append-only | Accepté | D-03, D-05, N-04 |
| [ADR-0008](ADR-0008-nommage-package-roles.md) | Package `com.ong.se` et codes de rôles | Accepté | B-13, B-14 |
| [ADR-0009](ADR-0009-rate-limiting-en-memoire.md) | Rate limiting d'authentification en mémoire | Accepté | A-10, N-02 |
| [ADR-0010](ADR-0010-politique-mot-de-passe-recuperation.md) | Politique de mot de passe et récupération hors bande | Accepté | N-01, N-02, N-03, A-04, A-05, A-06 |
| [ADR-0011](ADR-0011-securite-openapi-par-operation.md) | Sécurité OpenAPI déclarée opération par opération | Accepté | N-09 |
| [ADR-0012](ADR-0012-autorisation-permissions-perimetres.md) | Autorisation : permissions en autorités, cache versionné, périmètres | Accepté | U-09, U-10, N-06, B-12, ADR-0003 |
| [ADR-0013](ADR-0013-administration-utilisateurs-roles-permissions-affectations.md) | Administration des utilisateurs, rôles, permissions et affectations | Accepté | B-04, B-07, B-08, B-10, N-08, N-09, ADR-0012 |
| [ADR-0014](ADR-0014-consultation-journal-audit.md) | Consultation du journal d'audit | Accepté | D-01..D-05, N-04, N-09, ADR-0007 |
| [ADR-0026](ADR-0026-sessions-revocables-et-moindre-privilege-admin.md) | Sessions révocables, contrôle `sid` par requête, moindre privilège ADMIN | **Accepté (2026-12-05)** | B-05, B-06, B-09, N-02/N-03, N-06, M0-A1/A2/A6, ADR-0004, ADR-0012 |
