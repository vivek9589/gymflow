package com.gymflow.gymflow.payment.entity;

import com.gymflow.gymflow.payment.enums.PaymentMode;
import com.gymflow.gymflow.payment.enums.PaymentStatus;
import com.gymflow.gymflow.payment.enums.PaymentType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payments")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long memberId;

    @Column(nullable = false)
    private Long subscriptionId;

    @Column(nullable = false)
    private Long gymId;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMode paymentMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable =false)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentType paymentType;

    @Column(length = 255)
    private String transactionReference;

    @CreationTimestamp
    @Column(name="payment_time", nullable = false, updatable = false)
    private LocalDateTime paymentTime;
}