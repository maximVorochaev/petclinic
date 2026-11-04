CREATE TABLE vet_view (
    id BIGSERIAL PRIMARY KEY,
    vet_id BIGINT NOT NULL UNIQUE,
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    specialty VARCHAR(100),
    email VARCHAR(255),
    phone_number VARCHAR(30),
    active BOOLEAN NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL
);

CREATE INDEX idx_vet_view_vet_id_active ON vet_view (vet_id, active);

