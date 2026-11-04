package org.example.petclinicvet.kafka.outbox;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaTopics;
import org.example.petclinicvet.entity.IntegrationOutboxEvent;
import org.example.petclinicvet.entity.OutboxEventStatus;
import org.example.petclinicvet.repository.IntegrationOutboxEventRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Polls the Postgres outbox and publishes pending messages to Kafka.
 *
 * <p>This component intentionally waits for the Kafka broker acknowledgement before marking a row
 * as
 * published. If the app crashes before the mark, the message may be sent again later, so downstream
 * consumers must still be idempotent.</p>
 */
@Component
@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class OutboxRelayScheduler {

  private static final int MAX_RETRIES = 10;
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

  private final IntegrationOutboxEventRepository outboxRepository;
  private final KafkaTemplate<String, KafkaMessage> kafkaTemplate;

  // timeout for waiting for the Kafka producer send future to complete successfully
  // according to the configured producer acknowledgement policy.
  @Value("${petclinic.kafka.outbox.publish-timeout-seconds:10}")
  private long publishTimeoutSeconds;

  @Scheduled(fixedDelayString = "${petclinic.kafka.outbox.fixed-delay-ms:2000}")
  @Transactional
  public void publishPendingVetEvents() {
    List<IntegrationOutboxEvent> events = outboxRepository
        .findTop50ByStatusOrderByCreatedAtAsc(OutboxEventStatus.PENDING);

    if (events.isEmpty()) {
      return;
    }

    log.debug("Found {} pending outbox event(s) for Kafka publishing", events.size());
    for (IntegrationOutboxEvent event : events) {
      publishOne(event);
    }
  }

  private void publishOne(IntegrationOutboxEvent outboxEvent) {
    try {
      KafkaMessage message = OBJECT_MAPPER.readValue(outboxEvent.getPayload(), KafkaMessage.class);
      log.info(
          "Publishing outbox event to Kafka: outboxId={}, topic={}, key={}, type={}, messageId={}",
          outboxEvent.getId(), KafkaTopics.VET_EVENTS, outboxEvent.getEventKey(),
          message.messageType(), message.messageId());

      // kafkaTemplate.send(...).get(...) means: the application thread waits until Kafka producer reports the send as completed or failed.
      // waits until the Kafka producer send future completes successfully according to the configured producer acknowledgement policy.
      // If acks=0, then .get(...) can return successfully, but it does not mean that the Kafka leader confirmed the record.
      // implicit config:
      // spring.kafka.producer.acks=all
      // spring.kafka.producer.properties.enable.idempotence=true
      // so acks=all leader + required in-sync replicas confirmed write
      kafkaTemplate.send(KafkaTopics.VET_EVENTS, outboxEvent.getEventKey(), message)
          .get(publishTimeoutSeconds, TimeUnit.SECONDS);

      outboxEvent.markPublished();
      log.info("Published outbox event to Kafka: outboxId={}, messageId={}",
          outboxEvent.getId(), message.messageId());
    } catch (Exception ex) {
      if (ex instanceof InterruptedException) {
        Thread.currentThread().interrupt();
      }
      outboxEvent.markFailed(rootMessage(ex), MAX_RETRIES);
      log.warn("Failed to publish outbox event: outboxId={}, status={}, retryCount={}, error={}",
          outboxEvent.getId(), outboxEvent.getStatus(), outboxEvent.getRetryCount(),
          outboxEvent.getLastError());
    }
  }

  private String rootMessage(Exception ex) {
    Throwable root = ex;
    while (root.getCause() != null) {
      root = root.getCause();
    }
    return root.getClass().getSimpleName() + ": " + root.getMessage();
  }
}

