package org.example.core.kafka;

/**
 * Public payload for vet lifecycle events.
 *
 * <p>For delete events only {@code vetId} is strictly required; other fields may be null. Upsert
 * events should fill all business fields so visit-service can build its local projection without a
 * synchronous call back to vet-service.</p>
 */
public record VetEventPayload(
    Long vetId,
    String firstName,
    String lastName,
    String specialty,
    String email,
    String phoneNumber
) {
}

