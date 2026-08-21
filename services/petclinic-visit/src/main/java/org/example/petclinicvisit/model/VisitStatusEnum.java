package org.example.petclinicvisit.model;

import lombok.Getter;

@Getter
public enum VisitStatusEnum {
  SCHEDULED,
  COMPLETED,
  CANCELED;
  //TODO [Reverse Engineering] generate columns from DB
}