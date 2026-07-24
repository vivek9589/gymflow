package com.gymflow.gymflow.payment.dto.request;

import com.gymflow.gymflow.payment.enums.PaymentMode;
import com.gymflow.gymflow.payment.enums.PaymentType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class PaymentRequest {

    @NotNull
    private Long memberId;

    @NotNull
    private Long subscriptionId;

    @NotNull
    private Long gymId;

    @NotNull
    @DecimalMin(value = "0.00")
    private BigDecimal amount;

    @NotNull
    private PaymentMode paymentMode;

    @NotNull
    private PaymentType paymentType;

    private String transactionReference;

}
