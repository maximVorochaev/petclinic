package org.example.petclinicvet.mapper;

import org.example.petclinicvet.dto.request.CreateVetRequest;
import org.example.petclinicvet.entity.Vet;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class VetMapperTest {

  private final VetMapper mapper = Mappers.getMapper(VetMapper.class);

  @Test
  void toEntityShouldMapCreateRequest() {
    CreateVetRequest request = new CreateVetRequest(
        "Sam",
        "Brown",
        "Surgery",
        "sam.brown@example.com",
        "+123456789"
    );

    Vet result = mapper.toEntity(request);

    Assertions.assertEquals("Sam", result.getFirstName());
    Assertions.assertEquals("Brown", result.getLastName());
    Assertions.assertEquals("Surgery", result.getSpecialty());
    Assertions.assertEquals("sam.brown@example.com", result.getEmail());
    Assertions.assertEquals("+123456789", result.getPhoneNumber());
  }
}

