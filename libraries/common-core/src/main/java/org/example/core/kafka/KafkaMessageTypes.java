package org.example.core.kafka;

/**
 * Logical message type names placed into {@link KafkaMessage#messageType()}.
 *
 * <p>The type is part of the public message contract and is intentionally independent from Java
 * class names. This makes payload versioning and future non-Java consumers easier.</p>
 */
public final class KafkaMessageTypes {

  private KafkaMessageTypes() {
  }

  public static final String VET_CREATED = "vet.created";
  public static final String VET_UPDATED = "vet.updated";
  public static final String VET_DELETED = "vet.deleted";

  public static final String VISIT_SCHEDULE = "visit.schedule";
  public static final String VISIT_SCHEDULED = "visit.scheduled";
  public static final String VISIT_REJECTED = "visit.rejected";
  public static final String VISIT_CANCELLED = "visit.cancelled";
  public static final String VISIT_COMPLETED = "visit.completed";
}

