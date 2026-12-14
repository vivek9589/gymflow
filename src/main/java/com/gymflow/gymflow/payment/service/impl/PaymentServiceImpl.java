package com.gymflow.gymflow.payment.service.impl;


import com.gymflow.gymflow.member.dto.response.PaymentHistoryDTO;
import com.gymflow.gymflow.payment.dto.request.PaymentRequest;
import com.gymflow.gymflow.payment.entity.Payment;
import com.gymflow.gymflow.payment.entity.Subscription;
import com.gymflow.gymflow.payment.enums.PaymentStatus;
import com.gymflow.gymflow.payment.enums.SubscriptionStatus;
import com.gymflow.gymflow.payment.repository.PaymentRepository;
import com.gymflow.gymflow.payment.repository.SubscriptionRepository;
import com.gymflow.gymflow.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;

    @Override
    @Transactional
    public Payment addPayment(PaymentRequest request) {

        log.info(
                "Recording payment for memberId={}, subscriptionId={}",
                request.getMemberId(),
                request.getSubscriptionId()
        );

        Payment payment = Payment.builder()

                .memberId(request.getMemberId())

                .subscriptionId(request.getSubscriptionId())

                .gymId(request.getGymId())

                .amount(request.getAmount())

                .paymentMode(request.getPaymentMode())

                .paymentType(request.getPaymentType())

                .status(PaymentStatus.SUCCESS)

                .transactionReference(request.getTransactionReference())

                .build();

        Payment saved = paymentRepository.save(payment);

        log.info("Payment {} recorded successfully", saved.getId());

        return saved;

    }

    @Override
    public List<Payment> getPaymentsForMember(Long memberId) {

        return paymentRepository.findByMemberIdOrderByPaymentTimeDesc(memberId);

    }

}