<!-- Document ADR-0005-hachage-mots-de-passe.md du projet S&E. -->
# ADR-0005 — Hachage des mots de passe avec Argon2id

**Statut :** Accepté (validé le 2026-11-30 — décision A-09)
**Date :** 2026-11-30
**Sources :** Catalogue p. 5 (« Argon2id ou BCrypt ») ; Cahier NFR-SEC-01 p. 8.

## Contexte

Le catalogue autorise Argon2id ou BCrypt. Il faut un algorithme résistant aux attaques GPU/ASIC, avec paramètres configurables et possibilité de mise à niveau des hachages existants.

## Décision

- **Argon2id** via BouncyCastle, paramètres centralisés et versionnés (mémoire, itérations, parallélisme), encodés dans le hash pour permettre la vérification et la mise à niveau.
- Rehachage transparent à la connexion si les paramètres ont évolué.
- Politique de mot de passe : minimum 12 caractères, pas de composition artificielle imposée, vérification contre une liste de mots de passe compromis, contrôle à la création et au changement.
- Le hash n'est jamais journalisé ni renvoyé par l'API ; comparaison en temps constant.
- BCrypt reste un repli documenté si l'environnement d'exécution ne permet pas Argon2.

## Conséquences

- Meilleure résistance que BCrypt à paramètres équivalents.
- Coût mémoire/CPU à dimensionner (protection contre le déni de service et le brute force) ; à mesurer en E3/E8.
- Dépendance BouncyCastle à ajouter et à maintenir.

## Alternatives écartées

- BCrypt seul : acceptable mais moins résistant face aux attaques spécialisées ; conservé en repli.
- PBKDF2 : possible, moins recommandé pour un nouveau système.
- SHA-* simple ou salage maison : interdit.
