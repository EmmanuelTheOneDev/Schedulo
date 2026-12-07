package com.schedulo.common.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableKafka
@EnableScheduling
@ConditionalOnProperty(name = "schedulo.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaConfiguration {

    @Bean
    public NewTopic bookingCreatedTopic(
            @Value("${schedulo.kafka.booking-created-topic:booking-created}") String topicName,
            @Value("${schedulo.kafka.topic-partitions:1}") int partitions,
            @Value("${schedulo.kafka.topic-replicas:1}") int replicas) {
        return TopicBuilder.name(topicName)
                .partitions(partitions)
                .replicas(replicas)
                .build();
    }
}