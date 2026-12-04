-- Migration V43 : workflow rapports MVP (A2.5).
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS workflow_status VARCHAR(30) NOT NULL DEFAULT 'DRAFT';
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS submitted_at TIMESTAMP;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS reviewed_by UUID REFERENCES users(id);
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS review_comment TEXT;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS approved_at TIMESTAMP;
ALTER TABLE report_jobs ADD COLUMN IF NOT EXISTS rejected_at TIMESTAMP;
UPDATE report_jobs SET workflow_status = 'PUBLISHED' WHERE status = 'PUBLISHED' AND workflow_status = 'DRAFT';
UPDATE report_jobs SET workflow_status = 'APPROVED' WHERE status = 'SUCCESS' AND workflow_status = 'DRAFT';
