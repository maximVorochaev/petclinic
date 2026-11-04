package org.example.petclinicvisit.service;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.petclinicvisit.model.ProcessedKafkaMessage;
import org.example.petclinicvisit.repository.ProcessedKafkaMessageRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

/**
 * Small helper for at-least-once Kafka processing.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class IdempotencyService {

  private final ProcessedKafkaMessageRepository repository;

  public boolean alreadyProcessed(String messageId, String consumerGroup) {
    return repository.existsByMessageIdAndConsumerGroup(messageId, consumerGroup);
  }

  public void markProcessed(String messageId, String messageType, String consumerGroup) {
    ProcessedKafkaMessage processed = new ProcessedKafkaMessage();
    processed.setMessageId(messageId);
    processed.setMessageType(messageType);
    processed.setConsumerGroup(consumerGroup);
    processed.setProcessedAt(Instant.now());
    try {
      repository.save(processed);
      log.debug("Marked Kafka message processed: messageId={}, type={}, group={}",
          messageId, messageType, consumerGroup);
    } catch (DataIntegrityViolationException duplicate) {
      // Another consumer instance may have committed the marker first during a rebalance/retry race.
      log.info("Kafka message was already marked processed concurrently: messageId={}, group={}",
          messageId, consumerGroup);
    }
  }
}

