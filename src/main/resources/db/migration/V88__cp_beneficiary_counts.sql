-- Le chef de projet enregistre les beneficiaires de son projet : il doit aussi en voir le comptage
-- unique (sans donnee nominative ni sensible), dans la synthese et la vue d'ensemble.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN ('beneficiary:stats_unique', 'dashboard:beneficiary:read')
WHERE r.code = 'CP'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
