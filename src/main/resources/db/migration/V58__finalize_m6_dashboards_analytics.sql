-- Script SQL V58__finalize_m6_dashboards_analytics.sql : finalisation M6.
-- Migration strictement additive (V26/V27 conservees) : permissions de lecture
-- transverses, mappings des profils operationnels et index d'agregation.
-- ADMIN reste strictement technique (V52) : aucun droit metier dashboard.

-- 1. Permissions complementaires M6 -----------------------------------------
INSERT INTO permissions (id, code, resource, action, description, created_at) VALUES
    ('60000000-0000-0000-0000-000000000012','dashboard:overview:read','dashboard','overview_read','Lire la vue globale des tableaux de bord', NOW()),
    ('60000000-0000-0000-0000-000000000013','dashboard:filter:read','dashboard','filter_read','Lire les filtres disponibles des tableaux de bord', NOW()),
    ('60000000-0000-0000-0000-000000000014','dashboard:evaluation:read','dashboard','evaluation_read','Lire la synthese des evaluations et recommandations', NOW()),
    ('60000000-0000-0000-0000-000000000015','dashboard:profile:read','dashboard','profile_read','Lire son profil de tableau de bord', NOW())
ON CONFLICT (code) DO NOTHING;

-- 2. Mappings roles operationnels (jamais ADMIN) -----------------------------
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('DIR','COORD','CP','SE','SUP','FIN') AND p.code = 'dashboard:overview:read'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('DIR','COORD','CP','SE','SUP','AGENT','FIN','BAIL') AND p.code = 'dashboard:filter:read'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('DIR','COORD','CP','SE') AND p.code = 'dashboard:evaluation:read'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id FROM roles r, permissions p
WHERE r.code IN ('DIR','COORD','CP','SE','SUP','AGENT','FIN','BAIL') AND p.code = 'dashboard:profile:read'
  AND NOT EXISTS (SELECT 1 FROM role_permissions rp WHERE rp.role_id = r.id AND rp.permission_id = p.id);

-- 3. Index d'agregation (lecture seule, pas de nouvelle table) ---------------
CREATE INDEX IF NOT EXISTS idx_indicator_realisations_dashboard
    ON indicator_realisations (indicator_id, status, period_start, period_end);
CREATE INDEX IF NOT EXISTS idx_indicator_targets_dashboard
    ON indicator_targets (indicator_id, active, period_start, period_end);
CREATE INDEX IF NOT EXISTS idx_activity_progress_dashboard
    ON activity_progress (project_id, status, reported_at);
CREATE INDEX IF NOT EXISTS idx_project_activities_dashboard
    ON project_activities (project_id, status, end_date);
CREATE INDEX IF NOT EXISTS idx_interventions_dashboard
    ON interventions (project_id, status, occurred_at);
CREATE INDEX IF NOT EXISTS idx_beneficiary_projects_dashboard
    ON beneficiary_projects (project_id, direct_indirect);
CREATE INDEX IF NOT EXISTS idx_risks_dashboard
    ON risks (project_id, status, criticality);
CREATE INDEX IF NOT EXISTS idx_corrective_actions_dashboard
    ON corrective_actions (project_id, status, due_date);
CREATE INDEX IF NOT EXISTS idx_evaluations_dashboard
    ON evaluations (project_id, status);
CREATE INDEX IF NOT EXISTS idx_recommendations_dashboard
    ON recommendations (evaluation_id, status);
CREATE INDEX IF NOT EXISTS idx_budget_lines_dashboard
    ON budget_lines (project_id, currency);
CREATE INDEX IF NOT EXISTS idx_project_zones_dashboard
    ON project_zones (project_id, region_id, department_id, commune_id, village_id);
CREATE INDEX IF NOT EXISTS idx_dashboard_export_jobs_org_created
    ON dashboard_export_jobs (organization_id, created_at DESC);
