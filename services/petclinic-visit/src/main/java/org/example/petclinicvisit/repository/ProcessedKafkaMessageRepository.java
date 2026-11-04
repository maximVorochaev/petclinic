package org.example.petclinicvisit.repository;

import org.example.petclinicvisit.model.ProcessedKafkaMessage;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProcessedKafkaMessageRepository extends JpaRepository<ProcessedKafkaMessage, Long> {

  boolean existsByMessageIdAndConsumerGroup(String messageId, String consumerGroup);
}

