package com.ridehub.rideservice.kafka.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic rideCreatedTopic() {
        return new NewTopic("ride-created", 1, (short) 1);
    }

    @Bean
    public NewTopic rideAssignedTopic() {
        return new NewTopic("ride-assigned", 1, (short) 1);
    }

    @Bean
    public NewTopic rideStartedTopic() {
        return new NewTopic("ride-started", 1, (short) 1);
    }

    @Bean
    public NewTopic rideCompletedTopic() {
        return new NewTopic("ride-completed", 1, (short) 1);
    }

    @Bean
    public NewTopic rideCancelledTopic() {
        return new NewTopic("ride-cancelled", 1, (short) 1);
    }

}
