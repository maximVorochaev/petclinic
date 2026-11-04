package org.example.petclinicvisit.exception;

public class VetProjectionNotFoundException extends RuntimeException {

  public VetProjectionNotFoundException(Long vetId) {
    super("Vet %d is not available in local Kafka projection yet".formatted(vetId));
  }
}

