package org.example.petclinicvisit.exception;

import java.time.Instant;
import org.example.core.dto.response.ErrorResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;

@RestControllerAdvice
public class VisitExceptionHandler {

  @ExceptionHandler(InvalidVisitStatusException.class)
  public ResponseEntity<ErrorResponse> handleInvalidVisitStatusException(
      InvalidVisitStatusException ex, WebRequest request) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(
        new ErrorResponse(Instant.now(), HttpStatus.CONFLICT.value(),
            HttpStatus.CONFLICT.getReasonPhrase(), ex.getMessage(), request.getDescription(false)));
  }

  @ExceptionHandler(PastVisitDateException.class)
  public ResponseEntity<ErrorResponse> handlePastVisitDate(PastVisitDateException ex,
      WebRequest request) {
    return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(
        new ErrorResponse(Instant.now(), HttpStatus.BAD_REQUEST.value(),
            HttpStatus.BAD_REQUEST.getReasonPhrase(), ex.getMessage(),
            request.getDescription(false)));
  }

  @ExceptionHandler(VisitSlotTakenException.class)
  public ResponseEntity<ErrorResponse> handleVisitSlotTakenException(VisitSlotTakenException ex,
      WebRequest request) {
    return ResponseEntity.status(HttpStatus.CONFLICT).body(
        new ErrorResponse(Instant.now(), HttpStatus.CONFLICT.value(),
            HttpStatus.CONFLICT.getReasonPhrase(), ex.getMessage(), request.getDescription(false)));
  }

  @ExceptionHandler(VetProjectionNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleVetProjectionNotFoundException(
      VetProjectionNotFoundException ex, WebRequest request) {
    return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(
        new ErrorResponse(Instant.now(), HttpStatus.UNPROCESSABLE_ENTITY.value(),
            HttpStatus.UNPROCESSABLE_ENTITY.getReasonPhrase(), ex.getMessage(),
            request.getDescription(false)));
  }

  @ExceptionHandler(VisitBookingRequestNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleVisitBookingRequestNotFoundException(
      VisitBookingRequestNotFoundException ex, WebRequest request) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
        new ErrorResponse(Instant.now(), HttpStatus.NOT_FOUND.value(),
            HttpStatus.NOT_FOUND.getReasonPhrase(), ex.getMessage(), request.getDescription(false)));
  }

  @ExceptionHandler(VisitNotFoundException.class)
  public ResponseEntity<ErrorResponse> handleVisitNotFoundException(VisitNotFoundException ex,
      WebRequest request) {
    return ResponseEntity.status(HttpStatus.NOT_FOUND).body(
        new ErrorResponse(Instant.now(), HttpStatus.NOT_FOUND.value(),
            HttpStatus.NOT_FOUND.getReasonPhrase(), ex.getMessage(), request.getDescription(false)));
  }
}
