<!-- Document E8_BACKUP_RESTORE_RUNBOOK.md du projet S&E. -->
# E8 — Runbook sauvegarde/restauration PostgreSQL (Module 0)

> **Statut** : BROUILLON — procédure à exécuter et prouver en environnement cible.
> **Date** : 2026-12-01
> **Portée** : base PostgreSQL du socle (`se`), schéma/fonctions/triggers Flyway, données auth/RBAC/audit/référentiels.
> **Contrainte** : N-03/N-04 — pas de suppression physique des données métier critiques ; audit append-only.

## 1. Prérequis

- PostgreSQL client (`pg_dump`, `pg_restore`, `psql`) compatible 18.x.
- Accès réseau/credentials DB autorisés (secret manager/vault, pas de secret commité).
- Fenêtre de maintenance pour restauration.
- Stockage de sauvegarde chiffré et à accès restreint.

## 2. Sauvegarde logique (recommandée E8)

```bash
# Variables à fournir par l'environnement sécurisé
# export PGHOST=... PGPORT=5432 PGUSER=... PGPASSWORD=... PGDATABASE=se

# Dump format custom (compressé, restauration sélective possible)
pg_dump --format=custom --file=backup_se_$(date +%Y%m%d_%H%M%S).dump --no-owner --no-privileges "$PGDATABASE"

# Checksum du fichier
sha256sum backup_se_*.dump > backup_se_*.dump.sha256
```

## 3. Vérification intégrité sauvegarde

```bash
pg_restore --list backup_se_YYYYMMDD_HHMMSS.dump > /dev/null
sha256sum -c backup_se_YYYYMMDD_HHMMSS.dump.sha256
```

## 4. Restauration sur base vierge (preuve requise)

```bash
# Créer une base de preuve isolée
createdb se_restore_test

# Restaurer
pg_restore --dbname=se_restore_test --no-owner --no-privileges --clean --if-exists backup_se_YYYYMMDD_HHMMSS.dump

# Vérifications minimales
psql -d se_restore_test -c "SELECT count(*) FROM flyway_schema_history;"
psql -d se_restore_test -c "SELECT count(*) FROM users;"
psql -d se_restore_test -c "SELECT count(*) FROM roles;"
psql -d se_restore_test -c "SELECT count(*) FROM permissions;"
psql -d se_restore_test -c "SELECT count(*) FROM audit_events;"
psql -d se_restore_test -c "SELECT count(*) FROM regions;"
```

## 5. Contrôles post-restauration

- [ ] `flyway_schema_history` contient toutes les migrations V1..V14.
- [ ] Trigger immutabilité audit présent (`V11`).
- [ ] Comptes/roles/permissions seed présents.
- [ ] `mvnw -Dspring.datasource.url=...-restore-test verify` ou smoke applicatif passe.
- [ ] Aucune table métier critique vide de manière inattendue.
- [ ] Hash/checksum sauvegarde archivé.

## 6. RPO/RTO (À DÉFINIR)

| Paramètre | Valeur | Décision |
|---|---:|---|
| RPO | À définir | Métier/Infra |
| RTO | À définir | Métier/Infra |
| Fréquence backup | À définir | Infra |
| Rétention backups | À définir | Sécurité/Conformité |
| Chiffrement au repos | Requis | Infra/Sécurité |

## 7. Preuve E8 attendue

Joindre à la recette :
- date/heure exécution,
- commande utilisée (sans secrets),
- taille + checksum dump,
- résultat `pg_restore --list`,
- comptages post-restauration,
- résultat smoke/verify sur base restaurée,
- opérateur validant.
