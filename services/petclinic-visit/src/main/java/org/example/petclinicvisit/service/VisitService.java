package org.example.petclinicvisit.service;

import java.util.List;
import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitResponseDto;

public interface VisitService {

  List<VisitResponseDto> getAllVisits();

  VisitResponseDto createVisit(VisitRequestDto requestDto);
}
