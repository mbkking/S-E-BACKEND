-- V81 : droits complementaires des metiers financiers (M11).
--
-- Le comptable joint les factures, preuves de paiement et recus ; le financier consulte et
-- joint les pieces du controle. Le comptable consulte les projets pour l'imputation
-- analytique. Lecture seule sur les projets : aucun droit de modification.
--
-- Migration additive : aucun droit existant n'est retire.

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM (VALUES
    ('COMPTA', 'project:read'),
    ('COMPTA', 'document:read'), ('COMPTA', 'document:create'),
    ('FIN', 'document:read'), ('FIN', 'document:create')
) AS m(role_code, permission_code)
JOIN roles r ON r.code = m.role_code
JOIN permissions p ON p.code = m.permission_code
WHERE NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);
