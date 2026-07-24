package com.gymflow.gymflow.payment.service;

import com.gymflow.gymflow.member.dto.response.PaymentHistoryDTO;
import com.gymflow.gymflow.payment.dto.request.PaymentRequest;
import com.gymflow.gymflow.payment.entity.Payment;
import java.math.BigDecimal;
import java.util.List;

public interface PaymentService {
    Payment addPayment(PaymentRequest request);


    // Return raw Payment entities (not DTOs) to keep service layer consistent
    List<Payment> getPaymentsForMember(Long memberId);
}