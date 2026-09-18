package org.example.petclinicvisit.controller;

import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitResponseDto;
import org.example.petclinicvisit.service.VisitService;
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

  @GetMapping
  public ResponseEntity<List<VisitResponseDto>> getAllVisits() {
    return ResponseEntity.ok(visitService.getAllVisits());
  }

  @GetMapping("/{id}")
  public ResponseEntity<VisitResponseDto> getVisitById(@PathVariable Long id) {
    return ResponseEntity.ok(visitService.getVisitById(id));
  }

  @PostMapping
  public ResponseEntity<VisitResponseDto> createVisit(
      @RequestBody @Valid VisitRequestDto requestDto) {
    return ResponseEntity.ok(visitService.createVisit(requestDto));
  }
}
