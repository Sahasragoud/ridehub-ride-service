package com.ridehub.rideservice.kafka.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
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
    private final ObjectMapper objectMapper;

    @KafkaListener(
            topics = "payment-created",
            groupId = "ride-service")
    public void consumePaymentCreated(String message) {

        try {
            PaymentCreatedEvent event =
                    objectMapper.readValue(message, PaymentCreatedEvent.class);

            log.info(
                    "Received PaymentCreatedEvent for ride {}",
                    event.getRideId()
            );

            rideService.updatePaymentStatus(
                    event.getRideId(),
                    PaymentStatus.PENDING,
                    event.getPaymentId(),
                    event.getTransactionId()
            );

        } catch (Exception e) {
            log.error(
                    "Failed to process payment-created event: {}",
                    message,
                    e
            );
        }
    }

    @KafkaListener(
            topics = "payment-succeeded",
            groupId = "ride-service")
    public void consumePaymentSucceeded(String message) {

        try {
            PaymentSucceededEvent event =
                    objectMapper.readValue(message, PaymentSucceededEvent.class);

            log.info(
                    "Received PaymentSucceededEvent for ride {}",
                    event.getRideId()
            );

            rideService.updatePaymentStatus(
                    event.getRideId(),
                    PaymentStatus.SUCCESS,
                    event.getPaymentId(),
                    event.getTransactionId()
            );

        } catch (Exception e) {
            log.error(
                    "Failed to process payment-succeeded event: {}",
                    message,
                    e
            );
        }
    }

    @KafkaListener(
            topics = "payment-failed",
            groupId = "ride-service")
    public void consumePaymentFailed(String message) {

        try {
            PaymentFailedEvent event =
                    objectMapper.readValue(message, PaymentFailedEvent.class);

            log.info(
                    "Received PaymentFailedEvent for ride {}",
                    event.getRideId()
            );

            rideService.updatePaymentStatus(
                    event.getRideId(),
                    PaymentStatus.FAILED,
                    event.getPaymentId(),
                    event.getTransactionId()
            );

        } catch (Exception e) {
            log.error(
                    "Failed to process payment-failed event: {}",
                    message,
                    e
            );
        }
    }

    @KafkaListener(
            topics = "payment-timeout",
            groupId = "ride-service")
    public void consumePaymentTimeout(String message) {

        try {
            PaymentTimeoutEvent event =
                    objectMapper.readValue(message, PaymentTimeoutEvent.class);

            log.info(
                    "Received PaymentTimeoutEvent for ride {}",
                    event.getRideId()
            );

            rideService.updatePaymentStatus(
                    event.getRideId(),
                    PaymentStatus.TIMEOUT,
                    event.getPaymentId(),
                    event.getTransactionId()
            );

        } catch (Exception e) {
            log.error(
                    "Failed to process payment-timeout event: {}",
                    message,
                    e
            );
        }
    }

    @KafkaListener(
            topics = "payment-refunded",
            groupId = "ride-service")
    public void consumePaymentRefunded(String message) {

        try {
            PaymentRefundedEvent event =
                    objectMapper.readValue(message, PaymentRefundedEvent.class);

            log.info(
                    "Received PaymentRefundedEvent for ride {}",
                    event.getRideId()
            );

            rideService.updatePaymentStatus(
                    event.getRideId(),
                    PaymentStatus.REFUNDED,
                    event.getPaymentId(),
                    event.getRefundTransactionId()
            );

        } catch (Exception e) {
            log.error(
                    "Failed to process payment-refunded event: {}",
                    message,
                    e
            );
        }
    }

    @KafkaListener(
            topics = "payment-refund-failed",
            groupId = "ride-service")
    public void consumePaymentRefundFailed(String message) {

        try {
            PaymentRefundFailedEvent event =
                    objectMapper.readValue(
                            message,
                            PaymentRefundFailedEvent.class
                    );

            log.warn(
                    "Received PaymentRefundFailedEvent for ride {}",
                    event.getRideId()
            );

            // Keep payment status unchanged.

        } catch (Exception e) {
            log.error(
                    "Failed to process payment-refund-failed event: {}",
                    message,
                    e
            );
        }
    }
}