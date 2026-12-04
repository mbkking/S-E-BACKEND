<!-- ADR M11 services transversaux. -->
# ADR-0025 — Modèle M11 services transversaux

## Statut
Proposé (2026-12-04) — en attente validation M11-V01..V06.

## Contexte
Catalogue §12 p.37-38 définit reporting, imports, exports, paramètres et préférences notifications avec règles d'async job, figement rapport publié, respect périmètre/confidentialité, bilan import ligne par ligne, et notifications sans PII sensible. §13.1 p.39 identifie entités transversales Notification, Report, ImportJob, AuditEvent, OrganizationSetting.

## Décisions proposées
- **M11-V01** : MVP borné par socle jobs async + settings + préférences notifications + statut exports ; reports/imports fonctionnels bornés.
- **M11-V02** : modèle job persistant avec statut/progression/erreurs/artifact.
- **M11-V03** : artifacts via abstraction stockage M10, accès contrôlé courte durée.
- **M11-V04** : imports CSV/XLSX ligne par ligne avec rapport erreurs.
- **M11-V05** : paramètres non secrets et risk-matrix persistée avec validation métier.
- **M11-V06** : préférences notifications persistées ; émission réelle minimale/différée, sans PII sensible.

## Conséquences
- Aligne M6 exports et M10 stockage sur un pattern transversal.
- Nécessite arbitrages droits/formats/rétention avant implémentation.
