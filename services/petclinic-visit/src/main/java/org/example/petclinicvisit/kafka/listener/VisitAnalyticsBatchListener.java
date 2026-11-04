package org.example.petclinicvisit.kafka.listener;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaTopics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Lightweight analytics demo consumer.
 *
 * <p>This intentionally uses a separate consumer group from notifications. Both groups receive the
 * full event stream, which is the key Kafka consumer-group concept demonstrated here.</p>
 */
@Component
@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")
@Slf4j
public class VisitAnalyticsBatchListener {

  @KafkaListener(
      topics = KafkaTopics.VISIT_EVENTS,
      groupId = "analytics-service",
      containerFactory = "kafkaBatchListenerContainerFactory")
  public void onVisitEvents(@Payload List<KafkaMessage> messages) {
    Map<String, Long> countsByType = messages.stream()
        .collect(Collectors.groupingBy(KafkaMessage::messageType, Collectors.counting()));
    log.info("Analytics batch received {} visit event(s), countsByType={}",
        messages.size(), countsByType);
  }
}

