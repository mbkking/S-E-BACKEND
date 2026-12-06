<!-- Recette et inventaire M11 services transversaux. -->
# Recette M11 - Services transversaux

## Perimetre livre
- Migrations additives V36/V37/V43/V68 (anciennes conservees) : jobs/report/import/settings/preferences + colonnes tra?abilite + partage rapport + audit partage.
- Imports reels CSV/XLSX/XLS : projets, beneficiaires, indicateurs, regions, departements, communes, villages. Validation en-tete/colonnes, erreurs par ligne, idempotence SHA-256+type+demandeur, persistance metier reelle.
- Rapports reels : PROJECT/INDICATORS/REALISATIONS/BENEFICIARIES/RISKS/ACTIVITIES/EVALUATIONS, formats JSON/CSV/XLSX/PDF simples, workflow DRAFT->IN_REVIEW->APPROVED/REJECTED->PUBLISHED.
- Partage explicite rapport : cible user/role, permission, expiration, revocation, historique. Resolution effective utilisateur uniquement. Pas d'acces global BAIL/projet.
- Annulation jobs import/rapport (non termines). Garde-fou secrets parametres. Preferences notifications sans livraison reelle.

## Verification executee
- `mvnw clean test-compile` : OK.
- `TransversalIntegrationTest` : 6/6 PASS.
- `M11TransversalFinalizationIntegrationTest` : 2/2 PASS (import projet persiste + idempotence + rapport contient donnees reelles ; anti-fuite inter-org).
- `mvnw clean verify` : BUILD SUCCESS, 365 tests, 0 echec, 0 erreur.

## Residus
- Pas de worker async reel.
- PDF/XLSX simples (pas templates metier avances).
- Resolution role partage non branchee.
- Livraison notifications reelle non implementee.
- Regles import supplementaires (realisations/activites/partenaires) non validees.
