package com.ridehub.rideservice.kafka.consumer;

import com.ridehub.rideservice.kafka.dto.DriverAvailabilityChangedEvent;
import com.ridehub.rideservice.kafka.dto.DriverRegisteredEvent;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DriverEventConsumer {

    @KafkaListener(
            topics = "driver-registered",
            groupId = "ride-service")
    public void consumeDriverRegistered(
            DriverRegisteredEvent event) {

        log.info(
                "Driver {} registered.",
                event.getDriverId()
        );
    }

    @KafkaListener(
            topics = "driver-availability-changed",
            groupId = "ride-service")
    public void consumeDriverAvailabilityChanged(
            DriverAvailabilityChangedEvent event) {

        log.info(
                "Driver {} availability changed to {}",
                event.getDriverId(),
                event.isAvailable()
        );
    }
}