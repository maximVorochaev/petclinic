package org.example.petclinicvet.kafka.config;

import java.util.Map;
import org.apache.kafka.clients.admin.NewTopic;
import org.example.core.kafka.KafkaTopics;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Kafka infrastructure owned by vet-service.
 *
 * <p>The same topics are also safe to declare in other services: KafkaAdmin treats topic creation as
 * idempotent. Keeping the definitions near code documents expected partitions and cleanup policy.</p>
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(prefix = "petclinic.kafka", name = "enabled", havingValue = "true")
public class KafkaVetConfig {

  /**
   *  In KafkaVetConfig.java, Kafka topics are declared as Spring beans of type NewTopic.
   *
   * What happens:
   * - vetEventsTopic() defines topic KafkaTopics.VET_EVENTS
   * - vetEventsDltTopic() defines topic KafkaTopics.VET_EVENTS_DLT
   * - Spring Kafka detects NewTopic beans
   * - KafkaAdmin tries to create these topics in Kafka on application startup
   * - Creation is idempotent: if the topic already exists, it is not recreated
   *
   * So this code is infrastructure declaration for Kafka topics from the application side.
   * Important details:
   * .partitions(3) sets partition count
   * .replicas(1) sets replication factor
   * .configs(Map.of("cleanup.policy", "compact")) enables log compaction for VET_EVENTS
   *
   * @return new topic bean
   */
  @Bean
  public NewTopic vetEventsTopic() {
    return TopicBuilder.name(KafkaTopics.VET_EVENTS)
        .partitions(3)
        .replicas(1)
        // Compacting keeps the latest event per vet id, which is ideal for rebuilding projections.
        .configs(Map.of("cleanup.policy", "compact"))
        .build();
  }

  @Bean
  public NewTopic vetEventsDltTopic() {
    return TopicBuilder.name(KafkaTopics.VET_EVENTS_DLT)
        .partitions(3)
        .replicas(1)
        .build();
  }
}

