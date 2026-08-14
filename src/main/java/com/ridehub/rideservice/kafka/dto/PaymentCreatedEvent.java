package com.ridehub.rideservice.kafka.dto;

import com.ridehub.rideservice.enums.Currency;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
public class PaymentCreatedEvent {

    private Long paymentId;
    private Long rideId;
    private Long payerId;

    private BigDecimal amount;
    private Currency currency;

    private String transactionId;

    private LocalDateTime createdAt;
}