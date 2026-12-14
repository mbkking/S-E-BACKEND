-- Analyse : lecture croisee budget / realisation.
-- Le coordinateur et le chef de projet lisent deja les finances (finance:read) et valident les
-- depenses : ils voient le budget consomme dans l'analyse.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code = 'dashboard:budget:read'
WHERE r.code IN ('COORD', 'COORD_BIS', 'CP')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- Le financier compare l'argent consomme a l'avancement physique : il voit les activites
-- (comptages agreges, sans donnee nominative) et leur dynamique.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r JOIN permissions p ON p.code IN ('dashboard:activity:read', 'dashboard:trend:read')
WHERE r.code = 'FIN'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
