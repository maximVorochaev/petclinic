package org.example.petclinicvisit.kafka.config;

import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.example.core.kafka.KafkaMessage;
import org.example.core.kafka.KafkaTopics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.ConcurrentKafkaListenerContainerFactory;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")
public class KafkaVisitConfig {

  @Bean
  public NewTopic vetEventsTopic() {
    return TopicBuilder.name(KafkaTopics.VET_EVENTS)
        .partitions(3)
        .replicas(1)
        .configs(Map.of("cleanup.policy", "compact"))
        .build();
  }

  @Bean
  public NewTopic visitCommandsTopic() {
    return TopicBuilder.name(KafkaTopics.VISIT_COMMANDS).partitions(8).replicas(1).build();
  }

  @Bean
  public NewTopic visitEventsTopic() {
    return TopicBuilder.name(KafkaTopics.VISIT_EVENTS).partitions(8).replicas(1).build();
  }

  @Bean
  public NewTopic visitCommandsDltTopic() {
    return TopicBuilder.name(KafkaTopics.VISIT_COMMANDS_DLT).partitions(8).replicas(1).build();
  }

  @Bean
  public NewTopic visitEventsDltTopic() {
    return TopicBuilder.name(KafkaTopics.VISIT_EVENTS_DLT).partitions(8).replicas(1).build();
  }

  @Bean
  public NewTopic vetEventsDltTopic() {
    return TopicBuilder.name(KafkaTopics.VET_EVENTS_DLT).partitions(3).replicas(1).build();
  }

  /**
   * Common retry/DLT policy for single-record listeners.
   */
  @Bean
  public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, KafkaMessage> template) {
    DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(template,
        (consumerRecord, thrown) -> new TopicPartition(dltTopicFor(consumerRecord.topic()),
            consumerRecord.partition()));
    // Если listener упал, Spring Kafka попробует обработать record ещё несколько раз с паузой 1 секунда.
    // если, например, projectionService.apply(...) выбросил exception, Spring Kafka не сразу отправляет record в DLT. Сначала она retry-ит.
    return new DefaultErrorHandler(recoverer, new FixedBackOff(1_000L, 2L));
  }

  /**
   * Record factory used by business consumers that must retry and then publish failures to DLT.
   */
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, KafkaMessage> kafkaRecordListenerContainerFactory(
      ConsumerFactory<String, KafkaMessage> consumerFactory,
      DefaultErrorHandler kafkaErrorHandler) {
    ConcurrentKafkaListenerContainerFactory<String, KafkaMessage> factory =
        new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(consumerFactory);
    factory.setCommonErrorHandler(kafkaErrorHandler);
    return factory;
  }

  /**
   * Batch factory used by notification and analytics demo consumers.
   */
  @Bean
  public ConcurrentKafkaListenerContainerFactory<String, KafkaMessage> kafkaBatchListenerContainerFactory(
      ConsumerFactory<String, KafkaMessage> consumerFactory,
      DefaultErrorHandler kafkaErrorHandler) {
    ConcurrentKafkaListenerContainerFactory<String, KafkaMessage> factory =
        new ConcurrentKafkaListenerContainerFactory<>();
    factory.setConsumerFactory(consumerFactory);
    factory.setBatchListener(true);
    factory.setCommonErrorHandler(kafkaErrorHandler);
    return factory;
  }

  private String dltTopicFor(String sourceTopic) {
    return switch (sourceTopic) {
      case KafkaTopics.VET_EVENTS -> KafkaTopics.VET_EVENTS_DLT;
      case KafkaTopics.VISIT_COMMANDS -> KafkaTopics.VISIT_COMMANDS_DLT;
      case KafkaTopics.VISIT_EVENTS -> KafkaTopics.VISIT_EVENTS_DLT;
      default -> sourceTopic + ".dlt";
    };
  }
}

