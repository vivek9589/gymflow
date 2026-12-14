package com.gymflow.gymflow.payment.controller;

import com.gymflow.gymflow.common.dto.ApiResponse;
import com.gymflow.gymflow.payment.dto.request.PaymentRequest;
import com.gymflow.gymflow.payment.entity.Payment;
import com.gymflow.gymflow.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    @PostMapping
    public ResponseEntity<ApiResponse<Payment>> addPayment(
            @Valid @RequestBody PaymentRequest request) {

        log.info("Received payment request for memberId={}", request.getMemberId());

        Payment payment = paymentService.addPayment(request);

        return ResponseEntity.ok(
                ApiResponse.success(payment, "Payment recorded successfully.")
        );
    }
}