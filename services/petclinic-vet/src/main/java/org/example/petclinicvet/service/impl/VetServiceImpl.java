package org.example.petclinicvet.service.impl;

import java.util.List;
import lombok.RequiredArgsConstructor;
import org.example.core.kafka.KafkaMessageTypes;
import org.example.petclinicvet.dto.request.CreateVetRequest;
import org.example.petclinicvet.dto.request.UpdateVetRequest;
import org.example.petclinicvet.dto.response.VetResponse;
import org.example.petclinicvet.entity.Vet;
import org.example.petclinicvet.exception.VetNotFoundException;
import org.example.petclinicvet.mapper.VetMapper;
import org.example.petclinicvet.repository.VetRepository;
import org.example.petclinicvet.service.OutboxService;
import org.example.petclinicvet.service.VetService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@RequiredArgsConstructor
public class VetServiceImpl implements VetService {

  private final VetRepository vetRepository;
  private final VetMapper vetMapper;
  private final OutboxService outboxService;

  @Override
  public VetResponse create(CreateVetRequest request) {
    Vet vet = vetMapper.toEntity(request);
    Vet savedVet = vetRepository.save(vet);
    outboxService.enqueueVetEvent(savedVet, KafkaMessageTypes.VET_CREATED);
    return vetMapper.toResponse(savedVet);
  }

  @Override
  public List<VetResponse> createAll(List<CreateVetRequest> requests) {
    List<Vet> vets = vetMapper.toEntities(requests);
    List<Vet> savedVets = vetRepository.saveAll(vets);
    savedVets.forEach(vet -> outboxService.enqueueVetEvent(vet, KafkaMessageTypes.VET_CREATED));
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
    outboxService.enqueueVetEvent(updatedVet, KafkaMessageTypes.VET_UPDATED);
    return vetMapper.toResponse(updatedVet);
  }

  @Override
  public void delete(Long id) {
    Vet vet = findByIdOrThrow(id);
    outboxService.enqueueVetDeletedEvent(vet);
    vetRepository.delete(vet);
  }

  private Vet findByIdOrThrow(Long id) {
    return vetRepository.findById(id)
        .orElseThrow(() -> new VetNotFoundException(id));
  }
}

