package org.example.petclinicvet.entity;

/**
 * Delivery state of an outbox row.
 */
public enum OutboxEventStatus {
  PENDING,
  PUBLISHED,
  FAILED
}

