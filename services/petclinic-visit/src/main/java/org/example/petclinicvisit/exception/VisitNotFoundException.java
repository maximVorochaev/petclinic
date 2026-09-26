package org.example.petclinicvisit.exception;

public class VisitNotFoundException extends RuntimeException {

  public VisitNotFoundException(Long id) {
    super("Visit with id " + id + " was not found");
  }
}
