package org.example.petclinicvisit.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Async API request state for Kafka command processing.
 *
 * <p>The REST endpoint returns this request id with HTTP 202. The client can poll it while the
 * {@code visit-booking-processor} consumer group processes the Kafka command.</p>
 */
@Entity
@Table(name = "visit_booking_request")
@Getter
@Setter
public class VisitBookingRequest {

  @Id
  private UUID id;

  @Column(name = "command_id", nullable = false, unique = true)
  private String commandId;

  @Column(name = "pet_id", nullable = false)
  private Long petId;

  @Column(name = "vet_id", nullable = false)
  private Long vetId;

  @Column(name = "scheduled_at", nullable = false)
  private LocalDateTime scheduledAt;

  @Column(name = "reason")
  private String reason;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private VisitBookingRequestStatus status;

  @Column(name = "visit_id")
  private Long visitId;

  @Column(name = "error_code")
  private String errorCode;

  @Column(name = "error_message")
  private String errorMessage;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}

