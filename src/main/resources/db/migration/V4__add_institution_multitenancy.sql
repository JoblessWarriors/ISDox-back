CREATE TABLE institutions (
    id UUID PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    cif VARCHAR(255) NOT NULL UNIQUE,
    is_active BOOLEAN NOT NULL DEFAULT true,
    created_at TIMESTAMP(6) WITH TIME ZONE NOT NULL
);

INSERT INTO institutions (id, name, cif, is_active, created_at)
VALUES ('00000000-0000-0000-0000-000000000000', 'System Institution', 'SYSTEM', true, CURRENT_TIMESTAMP);

ALTER TABLE app_users ADD COLUMN institution_id UUID;
ALTER TABLE departments ADD COLUMN institution_id UUID;
ALTER TABLE audit_logs ADD COLUMN institution_id UUID;
ALTER TABLE dossiers ADD COLUMN institution_id UUID;
ALTER TABLE registry_entries ADD COLUMN institution_id UUID;
ALTER TABLE documents ADD COLUMN institution_id UUID;
ALTER TABLE chat_sessions ADD COLUMN institution_id UUID;
ALTER TABLE chat_messages ADD COLUMN institution_id UUID;

ALTER TABLE user_roles DROP CONSTRAINT IF EXISTS user_roles_role_check;
ALTER TABLE user_roles ADD CONSTRAINT user_roles_role_check CHECK (role IN ('OPERATOR','REGISTRAR','SPECIALIST','ARCHIVIST','INSTITUTION_ADMIN','SUPER_ADMIN'));

ALTER TABLE app_users ADD CONSTRAINT fk_app_users_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE departments ADD CONSTRAINT fk_departments_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE audit_logs ADD CONSTRAINT fk_audit_logs_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE dossiers ADD CONSTRAINT fk_dossiers_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE registry_entries ADD CONSTRAINT fk_registry_entries_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE documents ADD CONSTRAINT fk_documents_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE chat_sessions ADD CONSTRAINT fk_chat_sessions_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
ALTER TABLE chat_messages ADD CONSTRAINT fk_chat_messages_institution FOREIGN KEY (institution_id) REFERENCES institutions(id);
