ALTER TABLE documents ADD COLUMN metadata JSONB;
CREATE INDEX idx_documents_metadata ON documents USING GIN (metadata);
DROP TABLE IF EXISTS document_metadata;
