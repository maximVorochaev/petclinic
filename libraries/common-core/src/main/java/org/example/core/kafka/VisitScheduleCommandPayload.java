package org.example.core.kafka;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Payload of the asynchronous command that asks visit-service to schedule a visit.
 *
 * <p>The Kafka key for this command must be {@code vetId}; that keeps commands for the same vet in
 * one partition and preserves ordering for the double-booking rule.</p>
 */
public record VisitScheduleCommandPayload(
    UUID requestId,
    Long petId,
    Long vetId,
    LocalDateTime scheduledAt,
    String reason
) {
}

