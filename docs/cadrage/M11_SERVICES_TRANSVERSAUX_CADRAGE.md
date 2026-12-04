<!-- Document de cadrage M11 Services transversaux. -->
# Cadrage M11 — Services transversaux (reporting, imports, exports, paramètres)

## Métadonnées
- Module : M11 — Services transversaux
- Source : Catalogue API §12 p.37-38 ; entités transversales §13.1 p.39 (Notification, Report, ImportJob, AuditEvent, OrganizationSetting)
- Branche : `m11-services-transversaux`
- Statut : E0-E3 MVP livré sur branche (arbitrages M11-V01..V06 validés)
- Date : 2026-12-04

## Périmètre Catalogue (§12)
Complète les modules M1-M10 pour traitements lourds, rapports versionnés, imports, notifications et paramètres configurables.

## Règles métier / validations (SOURCE)
- Rapports lourds et imports asynchrones ; l'API retourne un `jobId` puis expose son état.
- Un rapport publié fige filtres, période, version de calcul et date d'extraction.
- Les exports respectent exactement les mêmes droits de périmètre et de confidentialité que les écrans.
- Les imports fournissent un bilan ligne par ligne : accepté, rejeté, avertissement et motif.
- Les notifications ne doivent pas divulguer de données nominatives sensibles dans leur contenu.

## Endpoints Catalogue
| Méthode | Endpoint | Fonction / paramètres principaux | Droits indicatifs |
|---|---|---|---|
| POST | `/reports/generate` | type, projectId, filters, period, format | Droit reporting |
| GET | `/reports` | liste rapports autorisés | Droit reporting |
| GET | `/reports/{reportId}` | métadonnées, filtres figés, statut | Périmètre |
| GET | `/reports/{reportId}/download` | URL signée courte durée | Périmètre |
| POST | `/reports/{reportId}/publish` | figer version et date d'extraction | SE / DIR |
| POST | `/imports/projects` | import projets CSV/XLSX | ADMIN / COORD |
| POST | `/imports/beneficiaries` | import bénéficiaires CSV/XLSX | SE habilité |
| POST | `/imports/indicators` | import indicateurs/réalisations | SE |
| GET | `/imports/{jobId}` | statut, compteurs, erreurs | Créateur / ADMIN |
| GET | `/imports/{jobId}/errors` | rapport détaillé erreurs de lignes | Créateur / ADMIN |
| GET | `/settings` | paramètres non secrets autorisés | ADMIN |
| PATCH | `/settings` | modifier paramètres configurables | ADMIN |
| GET | `/settings/risk-matrix` | échelle et seuils de criticité | ADMIN / CHEF DE PROJET lecture |
| PUT | `/settings/risk-matrix` | configurer échelle et seuils | ADMIN + validation métier |
| GET | `/notifications/preferences` | préférences de notification | Utilisateur |
| PUT | `/notifications/preferences` | canaux et types autorisés | Utilisateur |
| GET | `/exports/{jobId}` | statut export et lien de téléchargement | Créateur |

## Contrats JSON de référence (SOURCE)
- Aucun bloc "Contrats JSON de référence" explicite dans la section §12 extraite ; les champs cités dans le tableau sont traités comme SOURCE minimale. À VALIDER : schémas détaillés request/response avant E2.

## Arbitrages validés (M11-V01..V06)
- **M11-V01 (périmètre MVP)** : livrer d'abord socle jobs async + paramètres + préférences notifications + exports job status unifié ; reports/imports en MVP fonctionnel borné (formats/volumes limités), génération lourde différée si nécessaire. À VALIDER.
- **M11-V02 (modèle jobs)** : tables génériques `async_jobs`/`import_jobs`/`report_jobs` ou équivalent minimal avec statut `PENDING/RUNNING/SUCCESS/FAILED/CANCELLED`, progression, erreurs ligne, artifact ref. Réutiliser pattern M6 `dashboard_export_jobs` où pertinent. À VALIDER.
- **M11-V03 (stockage artifacts)** : réutiliser abstraction stockage M10 (`ObjectStorageService`) pour fichiers rapports/exports/import-errors ; URLs/tokens contrôlés courte durée, pas de bucket public. À VALIDER.
- **M11-V04 (imports)** : CSV/XLSX MVP avec validation ligne par ligne, rapport erreurs téléchargeable, idempotence/duplication à préciser par type d'import ; pas de rollback global silencieux. À VALIDER.
- **M11-V05 (paramètres/risk-matrix)** : `OrganizationSetting` pour paramètres non secrets ; risk-matrix persistée et branchée au calcul M9 (actuellement échelle 1-5 fixe MVP M9) avec validation métier/admin. À VALIDER.
- **M11-V06 (notifications)** : préférences utilisateur persistées ; émission notification réelle (email/in-app/push) hors MVP sauf interface/stockage minimal, contenu sans PII sensible. À VALIDER.

## Hors scope MVP (proposition)
- Moteur de reporting BI complet, templates PDF/Word avancés.
- Orchestration distribuée (queue externe) si non nécessaire ; simple job async local/DB d'abord.
- Connecteurs externes, webhooks sortants, notifications push mobile.

## Points ouverts
- Droits exacts "Droit reporting", "SE habilité", "Créateur / ADMIN" à mapper aux permissions RBAC existantes.
- Formats exacts reports/exports/imports et limites taille.
- Règle de publication/versioning rapport (immutabilité artefact).
- Politique de rétention des jobs/artifacts/erreurs.
