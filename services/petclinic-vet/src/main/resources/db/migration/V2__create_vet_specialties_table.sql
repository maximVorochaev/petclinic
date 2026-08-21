CREATE TABLE vet_specialties
(
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    created_at  TIMESTAMP    NOT NULL,
    updated_at  TIMESTAMP    NOT NULL
);

CREATE TABLE vet_specialty_assignments
(
    id           BIGSERIAL PRIMARY KEY,
    vet_id       BIGINT    NOT NULL REFERENCES vets (id) ON DELETE CASCADE,
    specialty_id BIGINT    NOT NULL REFERENCES vet_specialties (id) ON DELETE CASCADE,
    created_at   TIMESTAMP NOT NULL,
    updated_at   TIMESTAMP NOT NULL,
    UNIQUE (vet_id, specialty_id)
);