package org.example.petclinicvisit.repository;

import java.util.Optional;
import org.example.petclinicvisit.model.VetView;
import org.springframework.data.jpa.repository.JpaRepository;

public interface VetViewRepository extends JpaRepository<VetView, Long> {

  Optional<VetView> findByVetId(Long vetId);

  boolean existsByVetIdAndActiveTrue(Long vetId);
}

