package com.schedulo.common.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Tests the broker topic configuration without connecting to a Kafka cluster. */
class KafkaConfigurationTest {

    @Test
    void bookingCreatedTopic_usesConfiguredNameAndCapacity() {
        NewTopic topic = new KafkaConfiguration().bookingCreatedTopic("booking-events", 3, 2);

        assertEquals("booking-events", topic.name());
        assertEquals(3, topic.numPartitions());
        assertEquals(2, topic.replicationFactor());
    }
}