package org.example.petclinicvisit.service;

import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessageTypes;
import org.example.core.kafka.VetEventPayload;
import org.example.petclinicvisit.model.VetView;
import org.example.petclinicvisit.repository.VetViewRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Applies vet lifecycle events to the local projection table.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VetViewProjectionService {

  private final VetViewRepository repository;

  @Transactional
  public void apply(String messageType, VetEventPayload payload) {
    if (KafkaMessageTypes.VET_DELETED.equals(messageType)) {
      deactivate(payload);
      return;
    }
    if (KafkaMessageTypes.VET_CREATED.equals(messageType) || KafkaMessageTypes.VET_UPDATED.equals(messageType)) {
      upsert(payload);
      return;
    }
    throw new IllegalArgumentException("Unsupported vet event type: " + messageType);
  }

  @Transactional(readOnly = true)
  public boolean existsActiveVet(Long vetId) {
    return repository.existsByVetIdAndActiveTrue(vetId);
  }

  private void upsert(VetEventPayload payload) {
    VetView view = repository.findByVetId(payload.vetId()).orElseGet(VetView::new);
    view.setVetId(payload.vetId());
    view.setFirstName(payload.firstName());
    view.setLastName(payload.lastName());
    view.setSpecialty(payload.specialty());
    view.setEmail(payload.email());
    view.setPhoneNumber(payload.phoneNumber());
    view.setActive(true);
    view.setUpdatedAt(Instant.now());
    repository.save(view);
    log.info("Applied vet projection upsert: vetId={}, specialty={}", payload.vetId(), payload.specialty());
  }

  private void deactivate(VetEventPayload payload) {
    repository.findByVetId(payload.vetId()).ifPresentOrElse(view -> {
      view.setActive(false);
      view.setUpdatedAt(Instant.now());
      repository.save(view);
      log.info("Applied vet projection delete/deactivate: vetId={}", payload.vetId());
    }, () -> log.info("Received vet delete for unknown projection; ignoring: vetId={}", payload.vetId()));
  }
}

