package com.ridehub.rideservice.kafka.dto;

import lombok.Builder;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Builder
public class PaymentTimeoutEvent {

    private Long paymentId;

    private Long rideId;

    private String transactionId;

    private long duration;

    private LocalDateTime timeoutAt;
}