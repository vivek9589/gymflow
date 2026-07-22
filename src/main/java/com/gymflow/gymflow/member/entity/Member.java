package com.gymflow.gymflow.member.entity;

import com.gymflow.gymflow.gym.entity.Gym;
import com.gymflow.gymflow.member.enums.Gender;
import com.gymflow.gymflow.member.enums.MemberStatus;
import com.gymflow.gymflow.plan.entity.Plan;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal; // Add this import
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "members")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Member {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String phone;

    private String email;

    @Enumerated(EnumType.STRING) // Saves "MALE"/"FEMALE"/"OTHER" as strings in DB
    private Gender gender;

    private String bloodGroup;
    private Double weight;
    private Double height;

    private LocalDate dob;
    private String occupation;
    private String fatherName;
    private String permanentAddress;

    @Column(columnDefinition = "TEXT")
    private String medicalConditions;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @Column(name = "profile_picture_url")
    private String profilePictureUrl;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "gym_id", nullable = false)
    private Gym gym;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDate registrationDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MemberStatus status;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "plan_id")
    private Plan currentPlan;

    private LocalDate subscriptionStartDate;
    private LocalDate expiryDate;

    @Column(name = "check_in_token", unique = true, nullable = false)
    private String checkInToken;

    @Builder.Default
    @Column(nullable = false)
    private boolean deleted = false;

    private boolean whatsappEnabled = true;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    private LocalDateTime updatedAt;
}