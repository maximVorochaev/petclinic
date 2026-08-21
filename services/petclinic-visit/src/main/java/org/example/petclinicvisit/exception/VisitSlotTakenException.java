package org.example.petclinicvisit.exception;

public class VisitSlotTakenException extends RuntimeException {
  public VisitSlotTakenException(String message) {
    super(message);
  }
}
