CREATE TABLE visit (
    id BIGSERIAL PRIMARY KEY,
    pet_id BIGINT,
    vet_id BIGINT,
    scheduled_at TIMESTAMP WITHOUT TIME ZONE,
    reason text,
    status VARCHAR(255),
    created TIMESTAMP NOT NULL,
    updated TIMESTAMP NOT NULL
);