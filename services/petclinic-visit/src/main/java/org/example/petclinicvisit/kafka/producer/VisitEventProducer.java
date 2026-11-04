package org.example.petclinicvisit.kafka.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaTopics;
import org.example.core.kafka.VisitEventPayload;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class VisitEventProducer {

  private static final int EVENT_VERSION = 1;
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

  private final KafkaTemplate<String, KafkaMessage> kafkaTemplate;

  public void sendVisitEvent(String eventType, String key, String correlationId, VisitEventPayload payload) {
    String eventId = UUID.randomUUID().toString();
    KafkaMessage message = new KafkaMessage(
        eventId,
        eventType,
        EVENT_VERSION,
        Instant.now(),
        correlationId,
        OBJECT_MAPPER.valueToTree(payload)
    );

    log.info("Sending visit event to Kafka: topic={}, key={}, type={}, eventId={}, correlationId={}",
        KafkaTopics.VISIT_EVENTS, key, eventType, eventId, correlationId);
    kafkaTemplate.send(KafkaTopics.VISIT_EVENTS, key, message);
  }
}

