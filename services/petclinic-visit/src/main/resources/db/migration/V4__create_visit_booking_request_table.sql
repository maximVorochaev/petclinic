CREATE TABLE visit_booking_request (
    id UUID PRIMARY KEY,
    command_id VARCHAR(100) NOT NULL UNIQUE,
    pet_id BIGINT NOT NULL,
    vet_id BIGINT NOT NULL,
    scheduled_at TIMESTAMP WITHOUT TIME ZONE NOT NULL,
    reason TEXT,
    status VARCHAR(30) NOT NULL,
    visit_id BIGINT,
    error_code VARCHAR(100),
    error_message TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_visit_booking_request_status
    ON visit_booking_request (status);
CREATE INDEX idx_visit_booking_request_vet_slot
    ON visit_booking_request (vet_id, scheduled_at);

