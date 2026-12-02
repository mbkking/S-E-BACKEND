-- Script SQL V23__seed_m4_form_permissions.sql du module M4.
INSERT INTO permissions (id, code, resource, action, description, created_at)
SELECT gen_random_uuid(), v.code, v.resource, v.action, v.description, now()
FROM (VALUES
 ('form:read','form','read','Consulter les formulaires'),
 ('form:create','form','create','Creer un formulaire'),
 ('form:update','form','update','Modifier un formulaire brouillon'),
 ('form:validate','form','validate','Valider la structure du formulaire'),
 ('form:publish','form','publish','Publier un formulaire'),
 ('submission:read','submission','read','Consulter les soumissions'),
 ('submission:create','submission','create','Creer ou modifier une soumission brouillon'),
 ('submission:submit','submission','submit','Soumettre une soumission'),
 ('submission:validate_supervisor','submission','validate_supervisor','Valider une soumission niveau superviseur'),
 ('submission:validate','submission','validate','Valider une soumission niveau final'),
 ('submission:reject','submission','reject','Rejeter ou retourner une soumission'),
 ('submission:correct','submission','correct','Creer une version corrective'),
 ('sync:batch','sync','batch','Synchroniser un lot offline'),
 ('sync:status','sync','status','Consulter le statut de synchronisation'),
 ('attachment:upload','attachment','upload','Televerser une piece jointe'),
 ('import:collections','import','collections','Importer des collectes')
) AS v(code,resource,action,description)
WHERE NOT EXISTS (SELECT 1 FROM permissions p WHERE p.code=v.code);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.code IN (
 'form:read','form:create','form:update','form:validate','form:publish',
 'submission:read','submission:create','submission:submit','submission:validate_supervisor','submission:validate','submission:reject','submission:correct',
 'sync:batch','sync:status','attachment:upload','import:collections')
WHERE r.code='ADMIN' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.code IN (
 'form:read','form:create','form:update','form:validate','form:publish',
 'submission:read','submission:validate','submission:reject','import:collections')
WHERE r.code='SE' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.code IN (
 'form:read','submission:read','submission:validate_supervisor','submission:reject')
WHERE r.code='SUP' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id,p.id FROM roles r JOIN permissions p ON p.code IN (
 'form:read','submission:create','submission:submit','submission:correct','sync:batch','sync:status','attachment:upload')
WHERE r.code='AGENT' AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id=r.id AND rp.permission_id=p.id);
