package com.schedulo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

// Enables component scanning for the booking API, durable outbox, Kafka worker, and notification adapters.
@SpringBootApplication
public class ScheduloApplication {
    public static void main(String[] args) {
        SpringApplication.run(ScheduloApplication.class,args);
    }
}
