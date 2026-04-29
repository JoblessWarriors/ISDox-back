ALTER TABLE departments DROP CONSTRAINT IF EXISTS departments_name_key;
ALTER TABLE departments DROP CONSTRAINT IF EXISTS departments_code_key;

ALTER TABLE departments ADD CONSTRAINT uq_departments_institution_name UNIQUE (institution_id, name);
ALTER TABLE departments ADD CONSTRAINT uq_departments_institution_code UNIQUE (institution_id, code);
