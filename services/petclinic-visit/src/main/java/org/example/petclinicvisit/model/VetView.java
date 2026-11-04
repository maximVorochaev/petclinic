package org.example.petclinicvisit.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.Setter;

/**
 * Local read model of a vet, rebuilt from {@code petclinic.vet.events}.
 *
 * <p>This table is deliberately duplicated data. It removes a runtime HTTP dependency from booking
 * and demonstrates eventual consistency: a vet becomes usable by visit-service after the Kafka event
 * has been consumed.</p>
 */
@Entity
@Table(name = "vet_view")
@Getter
@Setter
public class VetView {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(name = "vet_id", nullable = false, unique = true)
  private Long vetId;

  @Column(name = "first_name")
  private String firstName;

  @Column(name = "last_name")
  private String lastName;

  @Column(name = "specialty")
  private String specialty;

  @Column(name = "email")
  private String email;

  @Column(name = "phone_number")
  private String phoneNumber;

  @Column(nullable = false)
  private boolean active;

  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;
}

