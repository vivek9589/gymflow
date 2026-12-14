package com.gymflow.gymflow.registration.entity;

import com.gymflow.gymflow.gym.entity.Gym;
import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.payment.enums.PaymentMode;
import com.gymflow.gymflow.plan.entity.Plan;
import com.gymflow.gymflow.registration.enums.PaymentStatus;
import com.gymflow.gymflow.registration.enums.RegistrationStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "registration_requests",
        indexes = {
                @Index(name = "idx_registration_phone", columnList = "phone"),
                @Index(name = "idx_registration_status", columnList = "registration_status"),
                @Index(name = "idx_registration_gym", columnList = "gym_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RegistrationRequest {

    // ============================================================
    // Primary Key
    // ============================================================

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // ============================================================
    // Personal Information
    // ============================================================

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 10)
    private String phone;

    private String email;

    @Enumerated(EnumType.STRING)
    private Gender gender;

    private LocalDate dob;

    private String bloodGroup;

    private Double height;

    private Double weight;

    private String occupation;

    private String fatherName;

    private String permanentAddress;

    @Column(columnDefinition = "TEXT")
    private String medicalConditions;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "profile_picture_url")
    private String profilePictureUrl;

    // ============================================================
    // Membership Details
    // ============================================================

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gym_id", nullable = false)
    private Gym gym;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id", nullable = false)
    private Plan plan;

    // ============================================================
    // Payment Snapshot
    // (Temporary until approved)
    // ============================================================

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMode paymentMode;

    @Builder.Default
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(length = 255)
    private String transactionReference;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private PaymentStatus paymentStatus = PaymentStatus.NOT_PAID;

    // ============================================================
    // Approval Workflow
    // ============================================================

    @Enumerated(EnumType.STRING)
    @Builder.Default
    @Column(nullable = false)
    private RegistrationStatus registrationStatus = RegistrationStatus.PENDING;

    private LocalDateTime approvedAt;

    private LocalDateTime rejectedAt;

    @Column(columnDefinition = "TEXT")
    private String rejectionReason;

    /*
    Later

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name="approved_by")
    private User approvedBy;
    */

    // ============================================================
    // Audit
    // ============================================================

    @Builder.Default
    @Column(nullable = false)
    private boolean deleted = false;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}