# Verify MVP

1. Démarrer PostgreSQL (ou Docker) et l'application (`mvnw spring-boot:run`).
2. Exécuter `docs/recette/smoke-mvp.ps1`.
3. Importer `docs/recette/postman-mvp.json` dans Postman.
4. Exécuter le login, copier `data.accessToken` dans la variable `token`.
5. Vérifier les endpoints métier selon périmètre/rôle.

Résultat attendu: health 200, login 200, endpoints protégés 200/403/404 selon droits et périmètre.
