package org.example.petclinicvisit.kafka.listener;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaMessageTypes;
import org.example.core.kafka.KafkaTopics;
import org.example.core.kafka.VisitScheduleCommandPayload;
import org.example.petclinicvisit.service.IdempotencyService;
import org.example.petclinicvisit.service.VisitCommandProcessingService;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.KafkaHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Consumer group that turns asynchronous visit booking commands into database side effects.
 *
 * <p>The producer sends these records with key = vetId. Kafka therefore keeps commands for the
 * same
 * vet in one partition and preserves ordering, which is important for the double-booking rule.</p>
 */
@Component
@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class VisitCommandListener {

  private static final String CONSUMER_GROUP = "visit-booking-processor";
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

  private final VisitCommandProcessingService processingService;
  private final IdempotencyService idempotencyService;

  @KafkaListener(
      topics = KafkaTopics.VISIT_COMMANDS,
      groupId = CONSUMER_GROUP,
      containerFactory = "kafkaRecordListenerContainerFactory")
  @Transactional
  public void onVisitScheduleCommand(@Payload KafkaMessage message,
      @Header(KafkaHeaders.RECEIVED_PARTITION) int partition,
      @Header(KafkaHeaders.OFFSET) int offset) {
    log.info(
        "Received visit command: messageId={}, type={}, correlationId={}, partition={}, offset={}",
        message.messageId(), message.messageType(), message.correlationId(),
        partition, offset);

    if (!KafkaMessageTypes.VISIT_SCHEDULE.equals(message.messageType())) {
      throw new IllegalArgumentException(
          "Unsupported visit command type: " + message.messageType());
    }

    if (idempotencyService.alreadyProcessed(message.messageId(), CONSUMER_GROUP)) {
      log.info("Skipping duplicate visit command: messageId={}, group={}",
          message.messageId(), CONSUMER_GROUP);
      return;
    }

    VisitScheduleCommandPayload payload = OBJECT_MAPPER.convertValue(message.payload(),
        VisitScheduleCommandPayload.class);
    processingService.process(message.messageId(), payload);
    idempotencyService.markProcessed(message.messageId(), message.messageType(), CONSUMER_GROUP);
  }
}

