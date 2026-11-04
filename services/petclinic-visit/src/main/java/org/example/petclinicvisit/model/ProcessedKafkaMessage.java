package org.example.petclinicvisit.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * Stores consumed Kafka message ids per consumer group.
 *
 * <p>Kafka delivery is at-least-once. This table makes consumers idempotent: a duplicate record can
 * be acknowledged without executing the business side effect twice.</p>
 */
@Entity
@Table(name = "processed_kafka_message")
@Getter
@Setter
public class ProcessedKafkaMessage {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "message_id", nullable = false)
  private String messageId;

  @Column(name = "message_type", nullable = false)
  private String messageType;

  @Column(name = "consumer_group", nullable = false)
  private String consumerGroup;

  @Column(name = "processed_at", nullable = false)
  private Instant processedAt;
}

