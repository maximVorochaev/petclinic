package org.example.petclinicvisit.service;

import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.example.core.kafka.VisitScheduleCommandPayload;
import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitBookingResponseDto;
import org.example.petclinicvisit.exception.VisitBookingRequestNotFoundException;
import org.example.petclinicvisit.kafka.producer.VisitCommandProducer;
import org.example.petclinicvisit.model.VisitBookingRequest;
import org.example.petclinicvisit.model.VisitBookingRequestStatus;
import org.example.petclinicvisit.repository.VisitBookingRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * REST-facing async booking facade.
 */
@Service
@RequiredArgsConstructor
public class VisitBookingService {

  private final VisitBookingRequestRepository bookingRequestRepository;
  private final VisitCommandProducer commandProducer;

  public VisitBookingResponseDto scheduleAsync(VisitRequestDto requestDto) {
    UUID requestId = UUID.randomUUID();
    String commandId = UUID.randomUUID().toString();
    VisitScheduleCommandPayload payload = new VisitScheduleCommandPayload(
        requestId,
        requestDto.petId(),
        requestDto.vetId(),
        requestDto.scheduledAt(),
        requestDto.reason()
    );

    Instant now = Instant.now();
    VisitBookingRequest request = new VisitBookingRequest();
    request.setId(requestId);
    request.setCommandId(commandId);
    request.setPetId(requestDto.petId());
    request.setVetId(requestDto.vetId());
    request.setScheduledAt(requestDto.scheduledAt());
    request.setReason(requestDto.reason());
    request.setStatus(VisitBookingRequestStatus.PENDING);
    request.setCreatedAt(now);
    request.setUpdatedAt(now);
    bookingRequestRepository.save(request);
    commandProducer.sendScheduleCommand(commandId, payload);
    return toDto(request);
  }

  @Transactional(readOnly = true)
  public VisitBookingResponseDto getStatus(UUID requestId) {
    VisitBookingRequest request = bookingRequestRepository.findById(requestId)
        .orElseThrow(() -> new VisitBookingRequestNotFoundException(requestId));
    return toDto(request);
  }

  private VisitBookingResponseDto toDto(VisitBookingRequest request) {
    return new VisitBookingResponseDto(
        request.getId(),
        request.getStatus(),
        request.getVisitId(),
        request.getPetId(),
        request.getVetId(),
        request.getScheduledAt(),
        request.getErrorCode(),
        request.getErrorMessage()
    );
  }
}



