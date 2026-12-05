-- V51 : retrait des droits de lecture nominative et documentaire du role ADMIN (B-09).
-- L'administration technique ne doit pas obtenir automatiquement l'acces aux donnees
-- nominatives des beneficiaires/menages ni au contenu des documents.
--
-- Sont retires (lecture uniquement) :
--   - beneficiary:read, beneficiary:read_nominative
--   - household:read, household:read_nominative
--   - document:read, document:read_sensitive, document:download
--
-- Justification de l'extension aux permissions "read" de liste : les endpoints de liste
-- (`GET /beneficiaries`, `GET /households`) renvoient aujourd'hui des champs nominatifs
-- (nom, telephone, piece d'identite, chef de menage) sans masquage. Conserver ces droits
-- aurait maintenu un contournement direct de B-09. Le masquage par defaut hors droit
-- nominatif (M8-V01) reste une amelioration a planifier.
--
-- Portee volontairement limitee a la LECTURE : les droits d'ecriture et de gestion
-- (beneficiary:create/update/duplicate_check/duplicate_resolve, household:create/update/
-- member_manage, document:create/update/archive/delete/integrity) sont conserves et leur
-- maintien reste soumis a validation metier (voir ADR-0026).
DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.code = 'ADMIN'
  AND p.code IN (
      'beneficiary:read',
      'beneficiary:read_nominative',
      'household:read',
      'household:read_nominative',
      'document:read',
      'document:read_sensitive',
      'document:download'
  );
