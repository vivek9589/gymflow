package com.gymflow.gymflow.member.dto.response;

import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.member.enums.MemberStatus;
import lombok.*;
import java.math.BigDecimal; // Add this import
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MemberResponse {
    private Long id;
    private String name;
    private String phone;
    private String email;
    private String bloodGroup;
    private Double weight;
    private Double height;
    private String occupation;
    private String permanentAddress;
    private String medicalConditions;
    private MemberStatus memberStatus;
    private String planName;
    private LocalDate registrationDate;
    private LocalDate expiryDate;
    //private BigDecimal initialPayment; // Changed from Double to BigDecimal
    private String checkInToken;

    @Getter private Gender gender; // <-- Added field
    @Getter private String notes; // <-- Added field
    @Getter private String profilePictureUrl; // <-- Added field

    // 🔑 New fields for renewal & history
    private LocalDate nextDueDate;
    private String digitalAccessPassLink;
    private List<PaymentHistoryDTO> paymentHistory;
    private List<RenewalOptionDTO> renewalOptions;
    // Add this field to your existing MemberResponse.java
    private List<SubscriptionHistoryDTO> planHistory;

}