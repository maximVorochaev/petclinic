package org.example.petclinicvet.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;
import lombok.Getter;
import lombok.Setter;

/**
 * Transactional outbox row.
 *
 * <p>The vet transaction writes this row together with the business entity. A separate scheduled
 * publisher then sends it to Kafka. This avoids the classic problem where the database commit
 * succeeds but the application crashes before {@code KafkaTemplate.send(...)}.</p>
 */
@Entity
@Table(name = "integration_outbox")
@Getter
@Setter
public class IntegrationOutboxEvent {

  @Id
  private UUID id;

  /**
   * The type of the aggregate that generated this event, e.g. "Vet".
   */
  @Column(name = "aggregate_type", nullable = false)
  private String aggregateType;

  /**
   * The id of the aggregate that generated this event, e.g. the vet id.
   */
  @Column(name = "aggregate_id", nullable = false)
  private String aggregateId;

  @Column(name = "event_type", nullable = false)
  private String eventType;

  /**
   * Kafka record key. For vet lifecycle events this is the vet id, preserving order per vet.
   */
  @Column(name = "event_key", nullable = false)
  private String eventKey;

  /**
   * Serialized {@code KafkaMessage}. Stored as text so the outbox table is technology-neutral.
   */
  @Column(nullable = false, columnDefinition = "TEXT")
  private String payload;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private OutboxEventStatus status;

  @Column(name = "retry_count", nullable = false)
  private int retryCount;

  @Column(name = "last_error", columnDefinition = "TEXT")
  private String lastError;

  @Column(name = "created_at", nullable = false)
  private Instant createdAt;

  @Column(name = "published_at")
  private Instant publishedAt;

  // Factory method for creating a new pending outbox event.
  public static IntegrationOutboxEvent pending(String aggregateType, String aggregateId,
      String eventType, String eventKey, String payload) {
    IntegrationOutboxEvent event = new IntegrationOutboxEvent();
    event.setId(UUID.randomUUID());
    event.setAggregateType(aggregateType);
    event.setAggregateId(aggregateId);
    event.setEventType(eventType);
    event.setEventKey(eventKey);
    event.setPayload(payload);
    event.setStatus(OutboxEventStatus.PENDING);
    event.setRetryCount(0);
    event.setCreatedAt(Instant.now());
    return event;
  }

  // Mark the event as published,
  // setting the published timestamp and clearing any previous error.
  public void markPublished() {
    this.status = OutboxEventStatus.PUBLISHED;
    this.publishedAt = Instant.now();
    this.lastError = null;
  }

  // Mark the event as failed, incrementing the retry count and recording the error message.
  public void markFailed(String error, int maxRetries) {
    this.retryCount++;
    this.lastError = error;
    // Keep transient failures retryable for a few rounds, then park them for inspection.
    this.status =
        this.retryCount >= maxRetries ? OutboxEventStatus.FAILED : OutboxEventStatus.PENDING;
  }
}

