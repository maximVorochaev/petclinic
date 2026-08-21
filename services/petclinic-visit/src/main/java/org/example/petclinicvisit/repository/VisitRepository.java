package org.example.petclinicvisit.repository;

import org.example.petclinicvisit.model.Visit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

public interface VisitRepository extends JpaRepository<Visit, Long> {}
