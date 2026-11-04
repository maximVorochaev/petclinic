package org.example.petclinicvet.repository;

import java.util.List;
import java.util.UUID;
import org.example.petclinicvet.entity.IntegrationOutboxEvent;
import org.example.petclinicvet.entity.OutboxEventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IntegrationOutboxEventRepository extends JpaRepository<IntegrationOutboxEvent, UUID> {

  /**
   * Small chunks keep the scheduler responsive and avoid holding a transaction for too long.
   */
  List<IntegrationOutboxEvent> findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus status);
}

