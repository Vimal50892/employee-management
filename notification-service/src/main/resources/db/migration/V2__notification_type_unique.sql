ALTER TABLE notification ADD COLUMN type VARCHAR(50) NOT NULL DEFAULT 'WELCOME';

ALTER TABLE notification ADD CONSTRAINT uk_notification_employee_type UNIQUE (employee_id,type);