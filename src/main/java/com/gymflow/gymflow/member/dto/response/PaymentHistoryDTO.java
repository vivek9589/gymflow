package com.gymflow.gymflow.member.dto.response;

import com.gymflow.gymflow.payment.enums.PaymentMode;
import com.gymflow.gymflow.payment.enums.PaymentStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PaymentHistoryDTO {
    private Long id;
    private BigDecimal amount;
    private PaymentMode paymentMode;
    private PaymentStatus paymentStatus;
    private String transactionRef;
    private LocalDateTime createdAt;
}