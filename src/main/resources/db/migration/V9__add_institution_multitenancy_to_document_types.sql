ALTER TABLE document_types DROP CONSTRAINT IF EXISTS document_types_name_key;

ALTER TABLE document_types ADD COLUMN institution_id UUID;

ALTER TABLE document_types ADD CONSTRAINT fk_document_types_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);

CREATE UNIQUE INDEX idx_document_types_name_institution_id ON document_types(name, institution_id);
