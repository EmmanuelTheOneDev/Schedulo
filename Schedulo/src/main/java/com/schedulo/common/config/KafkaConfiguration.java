package com.schedulo.common.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafka;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables the Kafka listener and outbox scheduler and provisions the booking event topic. */
@Configuration
@EnableKafka
@EnableScheduling
@ConditionalOnProperty(name = "schedulo.kafka.enabled", havingValue = "true", matchIfMissing = true)
public class KafkaConfiguration {

    /** Declares the topic used for confirmed booking events when Kafka administration is available. */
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