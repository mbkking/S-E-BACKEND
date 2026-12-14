-- V77 : repartition des droits du registre des risques (retour d'integration B35).
--
-- 1. La coordination (COORD, COORD_BIS) cloture les risques et verifie les mesures
--    d'attenuation de son perimetre, comme la coordination de projet. La verification
--    reste refusee au responsable de la mesure (controle applicatif, B34).
-- 2. La direction garde un role de supervision : lecture, carte des risques et, en plus,
--    l'historique des risques. Elle ne saisit ni ne cloture.
--
-- Migration additive : aucun droit existant n'est retire.

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('risk:close', 'risk:verify_mitigation')
WHERE r.code IN ('COORD', 'COORD_BIS')
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code = 'risk:history:read'
WHERE r.code = 'DIR'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
