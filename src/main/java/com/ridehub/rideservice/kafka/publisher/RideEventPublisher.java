package com.ridehub.rideservice.kafka.publisher;

import com.ridehub.rideservice.kafka.dto.*;
import com.ridehub.rideservice.kafka.dto.RideAssignedEvent;
import com.ridehub.rideservice.kafka.dto.RideCreatedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RideEventPublisher {

    private final KafkaTemplate<String, Object> kafkaTemplate;

    public void publishRideCreated(
            RideCreatedEvent event) {

        kafkaTemplate.send(
                "ride-created",
                event.getRideId().toString(),
                event
        );

        log.info(
                "Published PublishRideCreated for ride {}",
                event.getRideId()
        );
    }

    public void publishRideAssigned(
            RideAssignedEvent event) {

        kafkaTemplate.send(
                "ride-assigned",
                event.getRideId().toString(),
                event
        );

        log.info(
                "Published publishRideAssigned for ride {}",
                event.getRideId()
        );
    }

    public void publishRideStarted(
            RideStartedEvent event) {

        kafkaTemplate.send(
                "ride-started",
                event.getRideId().toString(),
                event
        );

        log.info(
                "Published publishRideStarted ride {}",
                event.getRideId()
        );
    }

    public void publishRideCompleted(
            RideCompletedEvent event) {

        kafkaTemplate.send(
                "ride-completed",
                event.getRideId().toString(),
                event
        );

        log.info(
                "Published PublishRideCompleted for ride {}",
                event.getRideId()
        );
    }

    public void publishRideCancelled(
            RideCancelledEvent event) {

        kafkaTemplate.send(
                "ride-cancelled",
                event.getRideId().toString(),
                event
        );

        log.info(
                "Published PublishRideCancelled for ride {}",
                event.getRideId()
        );
    }
}