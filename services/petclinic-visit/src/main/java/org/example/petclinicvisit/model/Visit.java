package org.example.petclinicvisit.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "visits")
public class Visit {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "vet_id")
  private Long vetId;

  @Column(name = "pet_id")
  private Long petId;

  @Column(name = "scheduled_at")
  private LocalDateTime scheduledAt;

  @Column(name = "reason")
  private String reason;

  @Enumerated(EnumType.STRING)
  @Column(name = "status")
  private VisitStatusEnum status;

  @Column(name = "created")
  private LocalDateTime createdAt;

  @Column(name = "updated")
  private LocalDateTime updatedAt;
}
