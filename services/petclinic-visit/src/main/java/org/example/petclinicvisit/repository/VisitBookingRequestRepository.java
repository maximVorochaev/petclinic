package org.example.petclinicvisit.repository;

import java.util.UUID;
import org.example.petclinicvisit.model.VisitBookingRequest;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitBookingRequestRepository extends JpaRepository<VisitBookingRequest, UUID> {
}

