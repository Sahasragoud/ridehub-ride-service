package com.ridehub.rideservice.kafka.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PaymentFailedEvent {

    private Long paymentId;

    private Long rideId;

    private String transactionId;

    private String reason;

    private LocalDateTime failedAt;
}