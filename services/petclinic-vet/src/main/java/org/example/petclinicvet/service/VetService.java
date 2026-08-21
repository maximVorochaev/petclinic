package org.example.petclinicvet.service;

import java.util.List;
import org.example.petclinicvet.dto.request.CreateVetRequest;
import org.example.petclinicvet.dto.request.UpdateVetRequest;
import org.example.petclinicvet.dto.response.VetResponse;

public interface VetService {

  VetResponse create(CreateVetRequest request);

  List<VetResponse> createAll(List<CreateVetRequest> requests);

  VetResponse getById(Long id);

  List<VetResponse> getAll();

  VetResponse update(Long id, UpdateVetRequest request);

  void delete(Long id);
}

