package org.example.petclinicvisit.exception;

public class InvalidVisitStatusException extends RuntimeException {

  public InvalidVisitStatusException(String message) {
    super(message);
  }
}
