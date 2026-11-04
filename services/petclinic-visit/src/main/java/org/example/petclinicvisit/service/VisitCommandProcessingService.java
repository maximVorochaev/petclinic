package org.example.petclinicvisit.service;

import java.time.Instant;
import java.time.LocalDateTime;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessageTypes;
import org.example.core.kafka.VisitEventPayload;
import org.example.core.kafka.VisitScheduleCommandPayload;
import org.example.petclinicvisit.kafka.producer.VisitEventProducer;
import org.example.petclinicvisit.model.Visit;
import org.example.petclinicvisit.model.VisitBookingRequest;
import org.example.petclinicvisit.model.VisitBookingRequestStatus;
import org.example.petclinicvisit.model.VisitStatusEnum;
import org.example.petclinicvisit.repository.VisitBookingRequestRepository;
import org.example.petclinicvisit.repository.VisitRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Handles the business side-effect of {@code visit.schedule} Kafka commands.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VisitCommandProcessingService {

  private final VisitRepository visitRepository;
  private final VisitBookingRequestRepository bookingRequestRepository;
  private final VetViewProjectionService vetViewProjectionService;
  private final VisitEventProducer visitEventProducer;

  @Transactional
  public void process(String commandId, VisitScheduleCommandPayload payload) {
    VisitBookingRequest request = bookingRequestRepository.findById(payload.requestId())
        .orElseThrow(() -> new IllegalStateException("Booking request not found: " + payload.requestId()));

    if (request.getStatus() != VisitBookingRequestStatus.PENDING) {
      log.info("Booking request already completed; skipping: requestId={}, status={}",
          request.getId(), request.getStatus());
      return;
    }

    if (!vetViewProjectionService.existsActiveVet(payload.vetId())) {
      reject(request, commandId, payload, "VET_NOT_AVAILABLE",
          "Vet is not present in the local Kafka projection yet");
      return;
    }

    if (payload.scheduledAt() == null || LocalDateTime.now().isAfter(payload.scheduledAt())) {
      reject(request, commandId, payload, "PAST_VISIT_DATE", "scheduledAt must be in the future");
      return;
    }

    if (visitRepository.existsByVetIdAndScheduledAtAndStatus(payload.vetId(), payload.scheduledAt(),
        VisitStatusEnum.SCHEDULED)) {
      reject(request, commandId, payload, "SLOT_TAKEN",
          "A vet cannot have two SCHEDULED visits at the same scheduledAt");
      return;
    }

    try {
      Visit visit = new Visit();
      visit.setPetId(payload.petId());
      visit.setVetId(payload.vetId());
      visit.setScheduledAt(payload.scheduledAt());
      visit.setReason(payload.reason());
      visit.setStatus(VisitStatusEnum.SCHEDULED);
      Visit saved = visitRepository.save(visit);

      request.setStatus(VisitBookingRequestStatus.SCHEDULED);
      request.setVisitId(saved.getId());
      request.setUpdatedAt(Instant.now());
      bookingRequestRepository.save(request);

      VisitEventPayload eventPayload = new VisitEventPayload(payload.requestId(), saved.getId(),
          saved.getPetId(), saved.getVetId(), saved.getScheduledAt(), saved.getStatus().name(),
          null, null);
      visitEventProducer.sendVisitEvent(KafkaMessageTypes.VISIT_SCHEDULED,
          String.valueOf(saved.getId()), commandId, eventPayload);
      log.info("Visit scheduled from Kafka command: commandId={}, requestId={}, visitId={}",
          commandId, payload.requestId(), saved.getId());
    } catch (DataIntegrityViolationException duplicateSlot) {
      // The unique partial index is a database backstop for concurrent commands/rebalances.
      reject(request, commandId, payload, "SLOT_TAKEN", "Visit slot is already taken");
    }
  }

  private void reject(VisitBookingRequest request, String commandId, VisitScheduleCommandPayload payload,
      String reasonCode, String message) {
    request.setStatus(VisitBookingRequestStatus.REJECTED);
    request.setErrorCode(reasonCode);
    request.setErrorMessage(message);
    request.setUpdatedAt(Instant.now());
    bookingRequestRepository.save(request);

    VisitEventPayload eventPayload = new VisitEventPayload(payload.requestId(), null, payload.petId(),
        payload.vetId(), payload.scheduledAt(), VisitBookingRequestStatus.REJECTED.name(), reasonCode,
        message);
    visitEventProducer.sendVisitEvent(KafkaMessageTypes.VISIT_REJECTED,
        payload.requestId().toString(), commandId, eventPayload);
    log.info("Visit schedule command rejected: commandId={}, requestId={}, reasonCode={}",
        commandId, payload.requestId(), reasonCode);
  }
}

