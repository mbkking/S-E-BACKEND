<!-- ADR M8 beneficiaires menages interventions. -->
# ADR-0022 — Modèle M8 bénéficiaires, ménages et interventions

## Statut
Accepté (2026-12-04) — M8-V01..V06 validés, MVP implémenté/testé.

## Contexte
Catalogue §9 définit individus/ménages, doublons, interventions, qualification direct/indirect, comptage unique et contraintes de sensibilité des données nominatives.

## Décisions proposées
- **M8-V01** : minimisation données nominatives, permissions nominatives dédiées, audit consultations sensibles.
- **M8-V02** : individus/ménages séparés, UUID opaques, membres historisés.
- **M8-V03** : direct/indirect porté par inscription projet et intervention.
- **M8-V04** : détection doublons heuristique simple, pas de fusion auto, décision humaine auditée.
- **M8-V05** : workflow intervention MVP + preuves UUID souples M10 ; comptage DISTINCT.
- **M8-V06** : contrôle périmètre projet + droits nominatifs.

## Conséquences
- MVP possible sans M10 ni moteur biométrique.
- Nécessite attention sécurité/RGPD avant exposition de données nominatives réelles.
