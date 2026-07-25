package com.ridehub.rideservice.paymentClient;

import com.ridehub.rideservice.paymentClient.dto.request.PaymentRequest;
import com.ridehub.rideservice.paymentClient.dto.response.PaymentResponse;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

@FeignClient(name = "payment-service",url = "${payment.service.url}")
public interface PaymentClient {

    @PostMapping("/api/internal/payments")
    PaymentResponse createPayment(
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            @RequestBody PaymentRequest request
    );

}
