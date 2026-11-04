package org.example.petclinicvet.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.VetEventPayload;
import org.example.petclinicvet.entity.IntegrationOutboxEvent;
import org.example.petclinicvet.entity.Vet;
import org.example.petclinicvet.repository.IntegrationOutboxEventRepository;
import org.springframework.stereotype.Service;

/**
 * Creates durable outbox rows for vet lifecycle events.
 *
 * <p>This service does not talk to Kafka. It only writes to Postgres, therefore callers can use it
 * safely inside the same transaction that changes the {@link Vet} aggregate.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OutboxService {

  private static final String AGGREGATE_TYPE_VET = "Vet";
  private static final int EVENT_VERSION = 1;
  private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper().findAndRegisterModules();

  private final IntegrationOutboxEventRepository outboxRepository;

  public void enqueueVetEvent(Vet vet, String eventType) {
    VetEventPayload payload = new VetEventPayload(
        vet.getId(),
        vet.getFirstName(),
        vet.getLastName(),
        vet.getSpecialty(),
        vet.getEmail(),
        vet.getPhoneNumber()
    );
    enqueue(vet.getId(), eventType, payload);
  }

  public void enqueueVetDeletedEvent(Vet vet) {
    // For deletes we keep the vet id and the last known business fields. Consumers may either
    // remove their projection or mark it inactive.
    enqueueVetEvent(vet, org.example.core.kafka.KafkaMessageTypes.VET_DELETED);
  }

  private void enqueue(Long vetId, String eventType, VetEventPayload payload) {
    try {
      String messageId = UUID.randomUUID().toString();
      KafkaMessage message = new KafkaMessage(
          messageId,
          eventType,
          EVENT_VERSION,
          Instant.now(),
          messageId,
          OBJECT_MAPPER.valueToTree(payload)
      );
      String serializedMessage = OBJECT_MAPPER.writeValueAsString(message);
      IntegrationOutboxEvent outboxEvent = IntegrationOutboxEvent.pending(
          AGGREGATE_TYPE_VET,
          String.valueOf(vetId),
          eventType,
          String.valueOf(vetId),
          serializedMessage
      );
      outboxRepository.save(outboxEvent);
      log.info("Queued vet Kafka event in outbox: outboxId={}, type={}, key={}, messageId={}",
          outboxEvent.getId(), eventType, outboxEvent.getEventKey(), messageId);
    } catch (JsonProcessingException ex) {
      throw new IllegalStateException("Cannot serialize vet event for outbox", ex);
    }
  }
}

