package org.example.petclinicvet.exception;

public class VetNotFoundException extends RuntimeException {

  public VetNotFoundException(Long id) {
    super("Vet with id " + id + " was not found");
  }
}

