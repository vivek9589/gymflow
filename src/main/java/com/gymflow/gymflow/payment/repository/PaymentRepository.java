package com.gymflow.gymflow.payment.repository;

import com.gymflow.gymflow.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByMemberId(Long memberId);
    List<Payment> findByMemberIdOrderByPaymentTimeDesc(Long memberId);

    // INDUSTRY STANDARD: Aggregate actual revenue directly from the transactional ledger within a timeframe
    @Query("""
    SELECT COALESCE(SUM(p.amount), 0)
    FROM Payment p
    WHERE p.gymId = :gymId
      AND p.status = com.gymflow.gymflow.payment.enums.PaymentStatus.SUCCESS
      AND p.paymentTime BETWEEN :start AND :end
    """)
    BigDecimal calculateRevenueForPeriod(
            @Param("gymId") Long gymId,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end
    );


    @Query("""
            SELECT COALESCE(SUM(p.amount),0)
            FROM Payment p
            WHERE p.gymId = :gymId
            AND p.status = com.gymflow.gymflow.payment.enums.PaymentStatus.SUCCESS
            AND FUNCTION('YEAR', p.paymentTime) = :year
            AND FUNCTION('MONTH', p.paymentTime) = :month
            """)
    BigDecimal calculateMonthlyRevenue(
            @Param("gymId") Long gymId,
            @Param("year") int year,
            @Param("month") int month
    );
}