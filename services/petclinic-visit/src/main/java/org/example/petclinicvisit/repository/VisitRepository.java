package org.example.petclinicvisit.repository;

import java.time.LocalDateTime;
import org.example.petclinicvisit.model.Visit;
import org.example.petclinicvisit.model.VisitStatusEnum;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VisitRepository extends JpaRepository<Visit, Long> {

  boolean existsByVetIdAndScheduledAtAndStatus(Long vetId, LocalDateTime scheduledAt,
      VisitStatusEnum status);
}
