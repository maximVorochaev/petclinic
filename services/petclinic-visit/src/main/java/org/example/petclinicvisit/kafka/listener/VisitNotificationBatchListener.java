package org.example.petclinicvisit.kafka.listener;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaTopics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

/**
 * Educational batch consumer for notifications.
 *
 * <p>In a real system this would call an email/SMS provider and store delivery logs. Here it logs a
 * batch to demonstrate that another consumer group can independently read the same visit event
 * stream without stealing records from analytics or booking processors.</p>
 */
@Component
@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")
@Slf4j
public class VisitNotificationBatchListener {

  @KafkaListener(
      topics = KafkaTopics.VISIT_EVENTS,
      groupId = "notification-service",
      containerFactory = "kafkaBatchListenerContainerFactory")
  public void onVisitEvents(@Payload List<KafkaMessage> messages) {
    log.info("Notification batch received {} visit event(s)", messages.size());
    messages.forEach(message -> log.info(
        "Simulated notification for visit event: messageId={}, type={}, correlationId={}",
        message.messageId(), message.messageType(), message.correlationId()));
  }
}

