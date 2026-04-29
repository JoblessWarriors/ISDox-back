CREATE INDEX idx_institutions_is_active ON institutions(is_active);

CREATE INDEX idx_app_users_institution_email ON app_users(institution_id, email);
CREATE INDEX idx_app_users_institution_id_num ON app_users(institution_id, identity_number);

CREATE INDEX idx_departments_institution_name ON departments(institution_id, name);
CREATE INDEX idx_departments_institution_code ON departments(institution_id, code);

CREATE INDEX idx_dossiers_institution_status ON dossiers(institution_id, status);
CREATE INDEX idx_dossiers_institution_dept ON dossiers(institution_id, department_id);

CREATE INDEX idx_registry_entries_tenant_reg ON registry_entries(institution_id, registration_year, registration_number);

CREATE INDEX idx_documents_institution_dossier ON documents(institution_id, dossier_id);

CREATE INDEX idx_audit_logs_institution_actor ON audit_logs(institution_id, actor_id, timestamp);
CREATE INDEX idx_audit_logs_institution_entity ON audit_logs(institution_id, entity_type, entity_id);

CREATE INDEX idx_chat_sessions_institution_user ON chat_sessions(institution_id, user_id);
CREATE INDEX idx_chat_messages_institution_session ON chat_messages(institution_id, session_id);

