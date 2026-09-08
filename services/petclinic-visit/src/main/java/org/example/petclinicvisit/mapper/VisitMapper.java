package org.example.petclinicvisit.mapper;

import java.util.List;
import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitResponseDto;
import org.example.petclinicvisit.model.Visit;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface VisitMapper {

  Visit visitRequestDtoToVisit(VisitRequestDto requestDto);

  VisitResponseDto visitToVisitResponseDto(Visit visit);

  List<VisitResponseDto> visitsToVisitResponseDtos(List<Visit> visits);
}
