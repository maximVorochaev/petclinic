package org.example.petclinicvet.mapper;

import java.util.List;
import org.example.petclinicvet.dto.request.CreateVetRequest;
import org.example.petclinicvet.dto.request.UpdateVetRequest;
import org.example.petclinicvet.dto.response.VetResponse;
import org.example.petclinicvet.entity.Vet;
import org.mapstruct.Mapper;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface VetMapper {

  Vet toEntity(CreateVetRequest request);

  List<Vet> toEntities(List<CreateVetRequest> requests);

  VetResponse toResponse(Vet vet);

  List<VetResponse> toResponses(List<Vet> vets);

  void updateEntity(UpdateVetRequest request, @MappingTarget Vet vet);
}

