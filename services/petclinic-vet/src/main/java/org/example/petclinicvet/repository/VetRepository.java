package org.example.petclinicvet.repository;

import org.example.petclinicvet.entity.Vet;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VetRepository extends JpaRepository<Vet, Long> {
}

