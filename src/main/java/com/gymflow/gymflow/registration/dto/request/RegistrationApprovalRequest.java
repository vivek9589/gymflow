package com.gymflow.gymflow.registration.dto.request;

import com.gymflow.gymflow.payment.enums.PaymentMode;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RegistrationApprovalRequest {

    /**
     * Membership Start Date
     * Defaults to today on frontend.
     */
    @NotNull(message = "Start date is required")
    private LocalDate startDate;

    /**
     * Amount received from member.
     */
    @NotNull(message = "Paid amount is required")
    @DecimalMin(value = "0.0", inclusive = true)
    private BigDecimal paidAmount;

    /**
     * Cash / UPI / Card
     */
    @NotNull(message = "Payment mode is required")
    private PaymentMode paymentMode;

    /**
     * Optional.
     * Example:
     * UPI ID
     * Bank Transaction ID
     * Receipt Number
     */
    private String transactionReference;

    /**
     * Internal notes.
     * Not visible to member.
     */
    private String notes;

}