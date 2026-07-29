package com.gymflow.gymflow.registration.dto.request;

import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.payment.enums.PaymentMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class RegistrationSubmissionRequest {

    // ============================================================
    // Personal Information
    // ============================================================

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Phone number is required")
    @Pattern(
            regexp = "^[6-9]\\d{9}$",
            message = "Enter a valid 10-digit mobile number"
    )
    private String phone;

    @Email(message = "Invalid email format")
    private String email;

    private Gender gender;

    private LocalDate dob;

    private String bloodGroup;

    private Double height;

    private Double weight;

    private String occupation;

    private String fatherName;

    private String permanentAddress;

    private String medicalConditions;

    private String notes;

    // ============================================================
    // Membership Details
    // ============================================================

    @NotNull(message = "Gym Id is required")
    private Long gymId;

    @NotNull(message = "Plan Id is required")
    private Long planId;

    // ============================================================
    // Payment Details
    // ============================================================

    @NotNull(message = "Payment mode is required")
    private PaymentMode paymentMode;

    @NotNull(message = "Paid amount is required")
    private BigDecimal paidAmount;

    private String transactionReference;
}