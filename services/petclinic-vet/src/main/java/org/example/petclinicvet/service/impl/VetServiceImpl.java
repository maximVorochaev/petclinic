package org.example.petclinicvet.service.impl;

import java.util.List;
import org.example.petclinicvet.dto.request.CreateVetRequest;
import org.example.petclinicvet.dto.request.UpdateVetRequest;
import org.example.petclinicvet.dto.response.VetResponse;
import org.example.petclinicvet.entity.Vet;
import org.example.petclinicvet.exception.VetNotFoundException;
import org.example.petclinicvet.mapper.VetMapper;
import org.example.petclinicvet.repository.VetRepository;
import org.example.petclinicvet.service.VetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
public class VetServiceImpl implements VetService {

  private final VetRepository vetRepository;
  private final VetMapper vetMapper;

  public VetServiceImpl(VetRepository vetRepository, VetMapper vetMapper) {
    this.vetRepository = vetRepository;
    this.vetMapper = vetMapper;
  }

  @Override
  public VetResponse create(CreateVetRequest request) {
    Vet vet = vetMapper.toEntity(request);
    Vet savedVet = vetRepository.save(vet);
    return vetMapper.toResponse(savedVet);
  }

  @Override
  public List<VetResponse> createAll(List<CreateVetRequest> requests) {
    List<Vet> vets = vetMapper.toEntities(requests);
    List<Vet> savedVets = vetRepository.saveAll(vets);
    return vetMapper.toResponses(savedVets);
  }

  @Override
  @Transactional(readOnly = true)
  public VetResponse getById(Long id) {
    Vet vet = findByIdOrThrow(id);
    return vetMapper.toResponse(vet);
  }

  @Override
  @Transactional(readOnly = true)
  public List<VetResponse> getAll() {
    return vetRepository.findAll()
        .stream()
        .map(vetMapper::toResponse)
        .toList();
  }

  @Override
  public VetResponse update(Long id, UpdateVetRequest request) {
    Vet vet = findByIdOrThrow(id);
    vetMapper.updateEntity(request, vet);
    Vet updatedVet = vetRepository.save(vet);
    return vetMapper.toResponse(updatedVet);
  }

  @Override
  public void delete(Long id) {
    Vet vet = findByIdOrThrow(id);
    vetRepository.delete(vet);
  }

  private Vet findByIdOrThrow(Long id) {
    return vetRepository.findById(id)
        .orElseThrow(() -> new VetNotFoundException(id));
  }
}

