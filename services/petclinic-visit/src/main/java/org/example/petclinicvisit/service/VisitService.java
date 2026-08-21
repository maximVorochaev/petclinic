package org.example.petclinicvisit.service;

import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitResponseDto;

public interface VisitService {

  VisitResponseDto createVisit(VisitRequestDto requestDto);
}
