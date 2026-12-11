-- V85: basic full-text search support for documents
ALTER TABLE documents ADD COLUMN IF NOT EXISTS search_vector tsvector
  GENERATED ALWAYS AS (to_tsvector('simple', coalesce(title,'') || ' ' || coalesce(description,'') || ' ' || coalesce(category,'') || ' ' || coalesce(tags::text,''))) STORED;

CREATE INDEX IF NOT EXISTS idx_documents_search_vector ON documents USING GIN (search_vector);
