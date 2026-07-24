package com.gymflow.gymflow.registration.dto.response;

import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.payment.enums.PaymentMode;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
public class RegistrationDetailsResponse {

    private Long id;

    private String name;

    private String phone;

    private String email;

    private Gender gender;

    private LocalDate dob;

    private Double height;

    private Double weight;

    private String bloodGroup;

    private String occupation;

    private String fatherName;

    private String permanentAddress;

    private String medicalConditions;

    private String remarks;

    private String profilePictureUrl;

    private String planName;

    private BigDecimal amount;

    private PaymentMode paymentMode;

    private PaymentStatus paymentStatus;

    private RegistrationStatus registrationStatus;

    private LocalDateTime approvedAt;

    private String rejectionReason;

    private LocalDateTime submittedAt;

}