package org.example.petclinicvisit.kafka.producer;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaMessageTypes;
import org.example.core.kafka.KafkaTopics;
import org.example.core.kafka.VisitScheduleCommandPayload;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class VisitCommandProducer {

  private static final int COMMAND_VERSION = 1;
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

  private final KafkaTemplate<String, KafkaMessage> kafkaTemplate;

  @Value("${petclinic.kafka.producer.send-timeout-seconds:10}")
  private long sendTimeoutSeconds;

  public void sendScheduleCommand(String commandId, VisitScheduleCommandPayload payload) {
    KafkaMessage message = new KafkaMessage(
        commandId,
        KafkaMessageTypes.VISIT_SCHEDULE,
        COMMAND_VERSION,
        Instant.now(),
        payload.requestId().toString(),
        OBJECT_MAPPER.valueToTree(payload)
    );

    String key = String.valueOf(payload.vetId());
    try {
      log.info("Sending visit schedule command to Kafka: topic={}, key={}, commandId={}, requestId={}",
          KafkaTopics.VISIT_COMMANDS, key, commandId, payload.requestId());
      kafkaTemplate.send(KafkaTopics.VISIT_COMMANDS, key, message)
          .get(sendTimeoutSeconds, TimeUnit.SECONDS);
    } catch (Exception ex) {
      throw new IllegalStateException("Failed to send visit schedule command to Kafka", ex);
    }
  }
}

