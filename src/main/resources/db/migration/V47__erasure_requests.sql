-- Migration V47 : demandes d effacement/anonymisation (A1.7 MVP).
CREATE TABLE erasure_requests (
    id UUID PRIMARY KEY,
    subject_type VARCHAR(40) NOT NULL,
    subject_id UUID NOT NULL,
    reason TEXT,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    requested_by UUID REFERENCES users(id),
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    approved_by UUID REFERENCES users(id),
    approved_at TIMESTAMP,
    executed_by UUID REFERENCES users(id),
    executed_at TIMESTAMP,
    result_note TEXT
);
CREATE INDEX idx_erasure_requests_status ON erasure_requests(status);
CREATE INDEX idx_erasure_requests_subject ON erasure_requests(subject_type, subject_id);
