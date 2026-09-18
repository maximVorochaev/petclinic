package org.example.petclinicvisit.service.impl;

import jakarta.persistence.EntityNotFoundException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.petclinicvisit.client.VetClient;
import org.example.petclinicvisit.client.dto.VetResponseDto;
import org.example.petclinicvisit.dto.request.VisitRequestDto;
import org.example.petclinicvisit.dto.response.VisitResponseDto;
import org.example.petclinicvisit.exception.PastVisitDateException;
import org.example.petclinicvisit.exception.VisitNotFoundException;
import org.example.petclinicvisit.exception.VisitSlotTakenException;
import org.example.petclinicvisit.mapper.VisitMapper;
import org.example.petclinicvisit.model.Visit;
import org.example.petclinicvisit.model.VisitStatusEnum;
import org.example.petclinicvisit.repository.VisitRepository;
import org.example.petclinicvisit.service.VisitService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class VisitServiceImpl implements VisitService {

  private final VisitRepository visitRepository;
  private final VisitMapper visitMapper;
  private final VetClient vetClient;


  @Override
  @Transactional(readOnly = true)
  public List<VisitResponseDto> getAllVisits() {
    return visitMapper.visitsToVisitResponseDtos(visitRepository.findAll());
  }

  @Override
  @Transactional(readOnly = true)
  public VisitResponseDto getVisitById(Long id) {
    return visitMapper.visitToVisitResponseDto(findByIdOrThrow(id));
  }

  @Override
  public VisitResponseDto createVisit(VisitRequestDto requestDto) {
    Visit newVisit = visitMapper.visitRequestDtoToVisit(requestDto);

    if (vetClient.getVetById(newVisit.getVetId()) == null) {
      throw new EntityNotFoundException("The vet doesn't exist.");
    }

    if (LocalDateTime.now().isAfter(newVisit.getScheduledAt())) {
      throw new PastVisitDateException("ScheduledAt must be in the future.");
    }

    if (visitRepository.existsByVetIdAndScheduledAtAndStatus(newVisit.getVetId(),
        newVisit.getScheduledAt(), VisitStatusEnum.SCHEDULED)) {
      throw new VisitSlotTakenException(
          "A vet cannot have two SCHEDULED visits at the same scheduledAt");
    }

    newVisit.setStatus(VisitStatusEnum.SCHEDULED);
    return visitMapper.visitToVisitResponseDto(visitRepository.save(newVisit));
  }

  private Visit findByIdOrThrow(Long id) {
    return visitRepository.findById(id)
        .orElseThrow(() -> new VisitNotFoundException(id));
  }
}
