package org.example.core.kafka;

/**
 * Centralized Kafka topic names used by the educational Petclinic Kafka flow.
 *
 * <p>Keeping topic names in one small shared class prevents hard-coded string drift while still
 * avoiding service-to-service dependencies on internal controllers, DTOs or entities.</p>
 */
public final class KafkaTopics {

  private KafkaTopics() {
  }

  // DLT (Dead Letter Topic / Топик «мертвых» писем)
  public static final String VET_EVENTS = "petclinic.vet.events";
  public static final String VET_EVENTS_DLT = VET_EVENTS + ".dlt";

  public static final String VISIT_COMMANDS = "petclinic.visit.commands";
  public static final String VISIT_COMMANDS_DLT = VISIT_COMMANDS + ".dlt";

  public static final String VISIT_EVENTS = "petclinic.visit.events";
  public static final String VISIT_EVENTS_DLT = VISIT_EVENTS + ".dlt";
}

