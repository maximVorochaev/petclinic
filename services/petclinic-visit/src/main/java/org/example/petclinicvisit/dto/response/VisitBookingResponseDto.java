package org.example.petclinicvisit.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;
import org.example.petclinicvisit.model.VisitBookingRequestStatus;

/**
 * Response for asynchronous booking requests.
 *
 * <p>POST returns this DTO immediately with 202 Accepted. The request later becomes SCHEDULED or
 * REJECTED when the Kafka command consumer finishes processing.</p>
 */
public record VisitBookingResponseDto(
    UUID requestId,
    VisitBookingRequestStatus status,
    Long visitId,
    Long petId,
    Long vetId,
    LocalDateTime scheduledAt,
    String errorCode,
    String errorMessage
) {
}

