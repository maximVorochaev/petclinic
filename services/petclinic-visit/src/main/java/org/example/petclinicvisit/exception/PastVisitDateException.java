package org.example.petclinicvisit.exception;

public class PastVisitDateException extends RuntimeException {

  public PastVisitDateException(String message) {
    super(message);
  }
}
