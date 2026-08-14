package com.ridehub.rideservice.kafka.dto;

import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RideCreatedEvent {

    private Long rideId;

    private Long riderId;

    private String pickupLocation;

    private String dropLocation;

    private LocalDateTime createdAt;

}