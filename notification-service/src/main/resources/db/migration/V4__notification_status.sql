-- Historical rows only recorded a welcome. Do not resend them on replay.
ALTER TABLE notification ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'RECORDED';
ALTER TABLE notification ALTER COLUMN status SET DEFAULT 'PENDING';
ALTER TABLE notification ADD CONSTRAINT notification_status_valid
    CHECK (status IN ('RECORDED', 'PENDING', 'SENT', 'FAILED'));
