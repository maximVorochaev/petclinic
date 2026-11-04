package org.example.petclinicvisit.controller;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitBookingResponseDto;
import org.example.petclinicvisit.dto.response.VisitResponseDto;
import org.example.petclinicvisit.service.VisitBookingService;
import org.example.petclinicvisit.service.VisitService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/visits")
@RequiredArgsConstructor
public class VisitController {

  private final VisitService visitService;
  private final VisitBookingService visitBookingService;

  @GetMapping
  public ResponseEntity<List<VisitResponseDto>> getAllVisits() {
    return ResponseEntity.ok(visitService.getAllVisits());
  }

  @GetMapping("/{id}")
  public ResponseEntity<VisitResponseDto> getVisitById(@PathVariable Long id) {
    return ResponseEntity.ok(visitService.getVisitById(id));
  }

  @PostMapping
  public ResponseEntity<VisitBookingResponseDto> createVisit(
      @RequestBody @Valid VisitRequestDto requestDto) {
    return ResponseEntity.status(HttpStatus.ACCEPTED).body(visitBookingService.scheduleAsync(requestDto));
  }

  @GetMapping("/requests/{requestId}")
  public ResponseEntity<VisitBookingResponseDto> getBookingRequestStatus(
      @PathVariable UUID requestId) {
    return ResponseEntity.ok(visitBookingService.getStatus(requestId));
  }
}
