package org.example.petclinicvisit.exception;

import java.util.UUID;

public class VisitBookingRequestNotFoundException extends RuntimeException {

  public VisitBookingRequestNotFoundException(UUID requestId) {
    super("Visit booking request %s not found".formatted(requestId));
  }
}

