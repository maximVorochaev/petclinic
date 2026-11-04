package org.example.petclinicvisit.kafka.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaTopics;
import org.example.core.kafka.VetEventPayload;
import org.example.petclinicvisit.service.IdempotencyService;
import org.example.petclinicvisit.service.VetViewProjectionService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class VetEventListener {

  private static final String CONSUMER_GROUP = "vet-projection-updater";
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

  private final VetViewProjectionService projectionService;
  private final IdempotencyService idempotencyService;

  /**
   * @param message the incoming Kafka envelop message
   * <p>The Kafka listener subscribes to the VET_EVENTS topic. groupId = "vet-projection-updater"
   * makes it part of that consumer group. onVetEvent(...) is called when a Kafka message arrives.
   * It checks idempotency, converts the payload to VetEventPayload, updates the projection, then
   * marks the message as processed.</p>
   */
  @KafkaListener(
      topics = KafkaTopics.VET_EVENTS,
      groupId = CONSUMER_GROUP,
      containerFactory = "kafkaRecordListenerContainerFactory")
  @Transactional
  public void onVetEvent(@Payload KafkaMessage message,
      @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
      @Header(KafkaHeaders.OFFSET) int offset) {
    log.info("Received vet event: messageId={}, type={}, correlationId={}, partition={}, offset={}",
        message.messageId(), message.messageType(), message.correlationId(), partition, offset);

    if (idempotencyService.alreadyProcessed(message.messageId(), CONSUMER_GROUP)) {
      log.info("Skipping duplicate vet event: messageId={}, group={}", message.messageId(),
          CONSUMER_GROUP);
      return;
    }
    // здесь нет try catch, потому что мы указали kafkaRecordListenerContainerFactory для этого слушателя
    // То есть все uncaught exceptions из listener-а теперь попадают в DefaultErrorHandler.

    // valueToTree alone returns a JsonNode. To convert that tree to VetEventPayload,
    // use convertValue on the tree or treeToValue.
    VetEventPayload payload = OBJECT_MAPPER.convertValue(message.payload(), VetEventPayload.class);
    projectionService.apply(message.messageType(), payload);
    idempotencyService.markProcessed(message.messageId(), message.messageType(), CONSUMER_GROUP);
  }
}

