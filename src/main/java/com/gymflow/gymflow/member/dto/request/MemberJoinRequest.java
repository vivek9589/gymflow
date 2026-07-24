package com.gymflow.gymflow.member.dto.request;


import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.payment.enums.PaymentMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
@Data
public class MemberJoinRequest {
    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "Phone is required")
    private String phone;

    private String email;
    private String bloodGroup;
    private Double weight;
    private Double height;
    private LocalDate dob;
    private String occupation;
    private String fatherName;
    private String permanentAddress;
    private String medicalConditions;

    private Gender gender; // Enum type
    private String notes;
    private String profilePictureUrl; // Passed after client uploads image to Cloudinary

    // Aligned to BigDecimal to prevent serialization mismatch with Frontend
    private BigDecimal paidAmount;
    private PaymentMode paymentMode;
    private String transactionReference;

    @NotNull(message = "Gym ID is required")
    private Long gymId;

    @NotNull(message = "Please select a membership plan")
    private Long planId;

    private LocalDate startDate;

}