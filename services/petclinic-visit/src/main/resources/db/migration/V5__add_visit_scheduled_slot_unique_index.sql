CREATE UNIQUE INDEX ux_visit_vet_scheduled_slot
    ON visit (vet_id, scheduled_at)
    WHERE status = 'SCHEDULED';

