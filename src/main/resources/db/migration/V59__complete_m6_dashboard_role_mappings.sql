-- Script SQL V59__complete_m6_dashboard_role_mappings.sql : completion des
-- mappings de profils M6 sur les sources desormais livrees.
-- Additif uniquement ; ADMIN reste exclu des droits metier (V52).

-- DIRECTION : execution terrain et couverture geographique en plus de V27/V58.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'DIR' AND p.code IN ('dashboard:activity:read','dashboard:geography:read')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- COORDINATION : beneficiaires agreges et tendances.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'COORD' AND p.code IN ('dashboard:beneficiary:read','dashboard:trend:read')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- CHEF DE PROJET : performance indicateurs et zones de son perimetre.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'CP' AND p.code IN ('dashboard:indicator:read','dashboard:geography:read')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- SUIVI-EVALUATION : execution terrain.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'SE' AND p.code = 'dashboard:activity:read'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- SUPERVISION : lecture agregee execution et geographie.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code = 'SUP' AND p.code IN ('dashboard:activity:read','dashboard:geography:read')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
