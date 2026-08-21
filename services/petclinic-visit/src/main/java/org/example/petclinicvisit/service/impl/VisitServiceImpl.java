package org.example.petclinicvisit.service.impl;

import lombok.AllArgsConstructor;
import lombok.RequiredArgsConstructor;
import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitResponseDto;
import org.example.petclinicvisit.repository.VisitRepository;
import org.example.petclinicvisit.service.VisitService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class VisitServiceImpl implements VisitService {

  private final VisitRepository visitRepository;


  @Override
  public VisitResponseDto createVisit(VisitRequestDto requestDto) {
    return null;
  }
}
