package org.example.core.kafka;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Public payload for visit lifecycle events produced after command processing.
 */
public record VisitEventPayload(
    UUID requestId,
    Long visitId,
    Long petId,
    Long vetId,
    LocalDateTime scheduledAt,
    String status,
    String reasonCode,
    String message
) {
}

