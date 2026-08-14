package com.ridehub.rideservice.kafka.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RideCancelledEvent {

    private Long rideId;

    private Long driverId;

    private Long riderId;

    private String reason;

    private LocalDateTime cancelledAt;

}
