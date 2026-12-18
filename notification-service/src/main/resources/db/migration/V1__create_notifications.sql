CREATE TABLE notification(
    id BIGSERIAL PRIMARY KEY,
    employee_id BIGINT NOT NULL,
    recipient VARCHAR(255) NOT NULL,
    message VARCHAR(500) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT now()
);