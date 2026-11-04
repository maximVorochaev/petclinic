package org.example.core.kafka;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;

/**
 * Versioned Kafka envelope shared by commands and events.
 *
 * <p>The envelope carries metadata used for tracing, retries and idempotency, while the payload is
 * stored as JsonNode so consumers can decide how to deserialize based on {@code messageType} and
 * {@code messageVersion}. This is intentionally close to what a Schema Registry-backed contract
 * would provide, but remains lightweight for the educational project.</p>
 *
 * @param messageId globally unique id used for deduplication
 * @param messageType logical type, for example {@code vet.created} or {@code visit.schedule}
 * @param messageVersion schema version of the payload
 * @param occurredAt producer-side timestamp
 * @param correlationId id propagated across command/event chains for debugging
 * @param payload versioned business payload
 */
public record KafkaMessage(
    String messageId,
    String messageType,
    int messageVersion,
    Instant occurredAt,
    String correlationId,
    JsonNode payload
) {
}
