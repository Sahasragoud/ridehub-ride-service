package com.ridehub.rideservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ridehub.rideservice.kafka.dto.DriverAvailabilityChangedEvent;
import com.ridehub.rideservice.kafka.dto.DriverRegisteredEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class DriverEventConsumer {

    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "driver-registered",
            groupId = "ride-service")
    public void consumeDriverRegistered(String message) {

        try {
            DriverRegisteredEvent event =
                    objectMapper.readValue(message, DriverRegisteredEvent.class);

            log.info(
                    "Driver {} registered.",
                    event.getDriverId()
            );

        } catch (Exception e) {
            log.error(
                    "Failed to process driver-registered event: {}",
                    message,
                    e
            );
        }
    }

    @KafkaListener(
            topics = "driver-availability-changed",
            groupId = "ride-service")
    public void consumeDriverAvailabilityChanged(String message) {

        try {
            DriverAvailabilityChangedEvent event =
                    objectMapper.readValue(
                            message,
                            DriverAvailabilityChangedEvent.class
                    );

            log.info(
                    "Driver {} availability changed to {}",
                    event.getDriverId(),
                    event.isAvailable()
            );

        } catch (Exception e) {
            log.error(
                    "Failed to process driver-availability-changed event: {}",
                    message,
                    e
            );
        }
    }
}