package org.example.petclinicvet.controller;

import jakarta.validation.Valid;
import java.util.List;
import org.example.petclinicvet.dto.request.CreateVetRequest;
import org.example.petclinicvet.dto.request.UpdateVetRequest;
import org.example.petclinicvet.dto.response.VetResponse;
import org.example.petclinicvet.service.VetService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/vets")
public class VetController {

  private final VetService vetService;

  public VetController(VetService vetService) {
    this.vetService = vetService;
  }

  @PostMapping
  public ResponseEntity<VetResponse> create(@Valid @RequestBody CreateVetRequest request) {
    VetResponse response = vetService.create(request);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @PostMapping("/batch")
  public ResponseEntity<List<VetResponse>> createBatch(
      @Valid @RequestBody List<CreateVetRequest> requests) {
    List<VetResponse> response = vetService.createAll(requests);
    return ResponseEntity.status(HttpStatus.CREATED).body(response);
  }

  @GetMapping("/{id}")
  public VetResponse getById(@PathVariable Long id) {
    return vetService.getById(id);
  }

  @GetMapping
  public List<VetResponse> getAll() {
    return vetService.getAll();
  }

  @PutMapping("/{id}")
  public VetResponse update(@PathVariable Long id, @Valid @RequestBody UpdateVetRequest request) {
    return vetService.update(id, request);
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    vetService.delete(id);
    return ResponseEntity.noContent().build();
  }
}

