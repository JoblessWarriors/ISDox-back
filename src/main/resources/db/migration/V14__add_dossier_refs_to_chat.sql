ALTER TABLE chat_messages DROP COLUMN IF EXISTS referenced_doc_id;
ALTER TABLE chat_messages ADD COLUMN referenced_dossier_ids JSONB;
