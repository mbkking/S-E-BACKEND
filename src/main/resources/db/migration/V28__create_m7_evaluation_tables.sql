-- V28 : Module 7 - evaluations, criteres OCDE-CAD, constats, recommandations.
CREATE TABLE IF NOT EXISTS evaluations (
    id UUID PRIMARY KEY,
    project_id UUID NOT NULL,
    type VARCHAR(30) NOT NULL,
    title VARCHAR(255) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PLANNED',
    planned_start DATE,
    planned_end DATE,
    lead_evaluator_id UUID,
    scope TEXT,
    submitted_at TIMESTAMPTZ,
    approved_at TIMESTAMPTZ,
    published_at TIMESTAMPTZ,
    version_number INT NOT NULL DEFAULT 1,
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evaluations_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluations_lead FOREIGN KEY (lead_evaluator_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_evaluations_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_evaluations_type CHECK (type IN ('INITIALE','MI_PARCOURS','FINALE','IMPACT')),
    CONSTRAINT ck_evaluations_status CHECK (status IN ('PLANNED','DRAFT','SUBMITTED','APPROVED','PUBLISHED'))
);

CREATE TABLE IF NOT EXISTS evaluation_criteria (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    criterion VARCHAR(30) NOT NULL,
    analysis TEXT,
    rating VARCHAR(30),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evaluation_criteria_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluations(id) ON DELETE CASCADE,
    CONSTRAINT ck_evaluation_criteria_criterion CHECK (criterion IN ('PERTINENCE','COHERENCE','EFFICACITE','EFFICIENCE','IMPACT','DURABILITE')),
    CONSTRAINT uq_evaluation_criteria UNIQUE (evaluation_id, criterion)
);

CREATE TABLE IF NOT EXISTS evaluation_questions (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    question_text TEXT NOT NULL,
    criterion VARCHAR(30),
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evaluation_questions_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluations(id) ON DELETE CASCADE,
    CONSTRAINT ck_evaluation_questions_criterion CHECK (criterion IS NULL OR criterion IN ('PERTINENCE','COHERENCE','EFFICACITE','EFFICIENCE','IMPACT','DURABILITE'))
);

CREATE TABLE IF NOT EXISTS evaluation_methods (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    method TEXT NOT NULL,
    sampling TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evaluation_methods_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluations(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS evaluation_findings (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    criterion VARCHAR(30),
    question_id UUID,
    finding_text TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_evaluation_findings_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluations(id) ON DELETE CASCADE,
    CONSTRAINT fk_evaluation_findings_question FOREIGN KEY (question_id) REFERENCES evaluation_questions(id) ON DELETE SET NULL,
    CONSTRAINT ck_evaluation_findings_criterion CHECK (criterion IS NULL OR criterion IN ('PERTINENCE','COHERENCE','EFFICACITE','EFFICIENCE','IMPACT','DURABILITE'))
);

CREATE TABLE IF NOT EXISTS evaluation_finding_evidence (
    id UUID PRIMARY KEY,
    finding_id UUID NOT NULL,
    document_id UUID NOT NULL,
    note TEXT,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_finding_evidence_finding FOREIGN KEY (finding_id) REFERENCES evaluation_findings(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS recommendations (
    id UUID PRIMARY KEY,
    evaluation_id UUID NOT NULL,
    criterion VARCHAR(30),
    title VARCHAR(255) NOT NULL,
    description TEXT,
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    owner_id UUID,
    due_date DATE,
    status VARCHAR(30) NOT NULL DEFAULT 'OPEN',
    verified_by UUID,
    verified_at TIMESTAMPTZ,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_recommendations_evaluation FOREIGN KEY (evaluation_id) REFERENCES evaluations(id) ON DELETE CASCADE,
    CONSTRAINT fk_recommendations_owner FOREIGN KEY (owner_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_recommendations_verified_by FOREIGN KEY (verified_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_recommendations_priority CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    CONSTRAINT ck_recommendations_status CHECK (status IN ('OPEN','IN_PROGRESS','IMPLEMENTED','VERIFIED','CANCELLED')),
    CONSTRAINT ck_recommendations_criterion CHECK (criterion IS NULL OR criterion IN ('PERTINENCE','COHERENCE','EFFICACITE','EFFICIENCE','IMPACT','DURABILITE'))
);

CREATE TABLE IF NOT EXISTS recommendation_updates (
    id UUID PRIMARY KEY,
    recommendation_id UUID NOT NULL,
    progress_comment TEXT,
    progress_percent INT,
    status VARCHAR(30),
    created_by UUID,
    created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT fk_recommendation_updates_recommendation FOREIGN KEY (recommendation_id) REFERENCES recommendations(id) ON DELETE CASCADE,
    CONSTRAINT fk_recommendation_updates_created_by FOREIGN KEY (created_by) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT ck_recommendation_updates_percent CHECK (progress_percent IS NULL OR (progress_percent >= 0 AND progress_percent <= 100)),
    CONSTRAINT ck_recommendation_updates_status CHECK (status IS NULL OR status IN ('OPEN','IN_PROGRESS','IMPLEMENTED','VERIFIED','CANCELLED'))
);

CREATE INDEX IF NOT EXISTS idx_evaluations_project ON evaluations(project_id);
CREATE INDEX IF NOT EXISTS idx_evaluations_status ON evaluations(status);
CREATE INDEX IF NOT EXISTS idx_evaluation_criteria_eval ON evaluation_criteria(evaluation_id);
CREATE INDEX IF NOT EXISTS idx_evaluation_questions_eval ON evaluation_questions(evaluation_id);
CREATE INDEX IF NOT EXISTS idx_evaluation_methods_eval ON evaluation_methods(evaluation_id);
CREATE INDEX IF NOT EXISTS idx_evaluation_findings_eval ON evaluation_findings(evaluation_id);
CREATE INDEX IF NOT EXISTS idx_finding_evidence_finding ON evaluation_finding_evidence(finding_id);
CREATE INDEX IF NOT EXISTS idx_recommendations_eval ON recommendations(evaluation_id);
CREATE INDEX IF NOT EXISTS idx_recommendations_owner ON recommendations(owner_id);
CREATE INDEX IF NOT EXISTS idx_recommendation_updates_rec ON recommendation_updates(recommendation_id);
