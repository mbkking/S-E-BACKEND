-- Le comptable et le responsable financier controlent les factures, recus et devis joints aux
-- depenses : ils doivent pouvoir les ouvrir (apercu) et les telecharger, pas seulement les lister.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN ('document:preview', 'document:download')
WHERE r.code IN ('COMPTA', 'FIN')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
