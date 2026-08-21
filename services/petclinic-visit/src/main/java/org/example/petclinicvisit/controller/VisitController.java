package org.example.petclinicvisit.controller;

import lombok.RequiredArgsConstructor;
import org.example.petclinicvisit.service.VisitService;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/visits")
@RequiredArgsConstructor
public class VisitController {

  private final VisitService visitService;


}
