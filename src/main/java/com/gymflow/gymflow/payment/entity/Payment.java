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

    private Long memberId;
    private Long subscriptionId;
    private Long gymId;

    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentMode paymentMode;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentType paymentType;

    private String transactionReference; // Manual reference ID or online gateway tracking token

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime paymentTime;

    @PrePersist
    public void prePersist() {
        this.paymentTime = LocalDateTime.now();
    }
}