package com.ridehub.rideservice.kafka.consumer;

import com.ridehub.rideservice.enums.PaymentStatus;
import com.ridehub.rideservice.kafka.dto.PaymentCreatedEvent;
import com.ridehub.rideservice.kafka.dto.PaymentFailedEvent;
import com.ridehub.rideservice.kafka.dto.PaymentRefundFailedEvent;
import com.ridehub.rideservice.kafka.dto.PaymentRefundedEvent;
import com.ridehub.rideservice.kafka.dto.PaymentSucceededEvent;
import com.ridehub.rideservice.kafka.dto.PaymentTimeoutEvent;
import com.ridehub.rideservice.service.interfaces.RideService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentEventConsumer {

    private final RideService rideService;

    @KafkaListener(
            topics = "payment-created",
            groupId = "ride-service")
    public void consumePaymentCreated(
            PaymentCreatedEvent event) {

        log.info("Received PaymentCreatedEvent for ride {}", event.getRideId());

        rideService.updatePaymentStatus(
                event.getRideId(),
                PaymentStatus.PENDING,
                event.getPaymentId(),
                event.getTransactionId()
        );
    }

    @KafkaListener(
            topics = "payment-succeeded",
            groupId = "ride-service")
    public void consumePaymentSucceeded(
            PaymentSucceededEvent event) {

        log.info("Received PaymentSucceededEvent for ride {}", event.getRideId());

        rideService.updatePaymentStatus(
                event.getRideId(),
                PaymentStatus.SUCCESS,
                event.getPaymentId(),
                event.getTransactionId()
        );
    }

    @KafkaListener(
            topics = "payment-failed",
            groupId = "ride-service")
    public void consumePaymentFailed(
            PaymentFailedEvent event) {

        log.info("Received PaymentFailedEvent for ride {}", event.getRideId());

        rideService.updatePaymentStatus(
                event.getRideId(),
                PaymentStatus.FAILED,
                event.getPaymentId(),
                event.getTransactionId()
        );
    }

    @KafkaListener(
            topics = "payment-timeout",
            groupId = "ride-service")
    public void consumePaymentTimeout(
            PaymentTimeoutEvent event) {

        log.info("Received PaymentTimeoutEvent for ride {}", event.getRideId());

        rideService.updatePaymentStatus(
                event.getRideId(),
                PaymentStatus.TIMEOUT,
                event.getPaymentId(),
                event.getTransactionId()
        );
    }

    @KafkaListener(
            topics = "payment-refunded",
            groupId = "ride-service")
    public void consumePaymentRefunded(
            PaymentRefundedEvent event) {

        log.info("Received PaymentRefundedEvent for ride {}", event.getRideId());

        rideService.updatePaymentStatus(
                event.getRideId(),
                PaymentStatus.REFUNDED,
                event.getPaymentId(),
                event.getRefundTransactionId()
        );
    }

    @KafkaListener(
            topics = "payment-refund-failed",
            groupId = "ride-service")
    public void consumePaymentRefundFailed(
            PaymentRefundFailedEvent event) {

        log.warn("Received PaymentRefundFailedEvent for ride {}", event.getRideId());

        // Keep payment status unchanged.
        // Only log for now.
    }

}