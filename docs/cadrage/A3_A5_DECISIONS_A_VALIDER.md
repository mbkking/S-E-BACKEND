# A3-A5 Decisions A Valider

## Statut
Document de cadrage. Aucune decision metier non prouvee n est implementee comme regle definitive. Les choix MVP ci-dessous sont proposes pour validation.

## A3 - Priorite P2
- A3.1 Tableau de bord analytique consolidation (NFR-DASH-01): MVP dashboards M6 livre; consolidation avancee multi-source a cadrer.
- A3.2 Rate limiting en profondeur + CAPTCHA adaptatif (NFR-SEC-06): rate limiting applicatif basique present; CAPTCHA adaptatif non implemente (dependance produit/infra).
- A3.3 Restauration / PRA (NFR-OPS-03): procedure infra/ops a definir (hors code applicatif).
- A3.4 RGPD / retention / effacement (NFR-DAT-01): A1.7 non implemente; arbitrage metier/juridique requis avant code.
- A3.5 Documentation exploitation: smoke + postman MVP fournis; guide ops complet a completer avec infra cible.
- A3.6 Accessibilite i18n (NFR-UX-01): non implemente (frontend/UX).

## A4 - Harmonisation
- A4.1 Jobs: endpoint canonique `GET /api/v1/exports/{jobId}` conserve; endpoints modules conserves pour compatibilite.
- A4.2 Enums/nomenclatures: alignement progressif; valeurs existantes conservees pour compatibilite.
- A4.3 Routes historiques CDC: non reintroduites sauf besoin prouve.
- A4.4 Depots fichiers: unification cible M10; M4 attachments historiques encore presents (dette).
- A4.5 Plan de tests: suite integration verte (234 tests); complements 401/400/404/Postman a poursuivre.

## A5 - Decisions metier a obtenir (bloquantes pour gel contrat)
- A1.2 partage bailleurs/partenaires (RG-31).
- A1.7 privacy/anonymisation/effacement.
- A2.5 workflow rapports + gabarits bailleurs.
- A2.6 delegations d approbation.
- A2.7 MFA/appareils/session lifecycle complet.
- A2.10 budget (perimetre).
- Regles de visibilite transversale recommandations/evaluations hors projet (MVP actuel: projectId requis).

## Hypotheses MVP deja prises (a valider)
- A2.4 archive/expire/reactivate via `form:publish`.
- A2.8 split/transfer via `household:member_manage`.
- A1.5 missions terrain sous `project:manage_structure/read`.
- A2.1b imports geo via `reference:manage`.
