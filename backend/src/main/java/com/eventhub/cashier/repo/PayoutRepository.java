package com.eventhub.cashier.repo;

import com.eventhub.cashier.entity.Payout;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PayoutRepository extends JpaRepository<Payout, Long> {

    Optional<Payout> findByRegistrationId(Long registrationId);

    Optional<Payout> findByCode(String code);

    /** Khoảng thời gian nửa mở: [from, to). */
    @Query("""
            SELECT COALESCE(SUM(p.refundAmount), 0) FROM Payout p
            WHERE (:eventId IS NULL OR p.registration.event.id = :eventId)
              AND (:from IS NULL OR p.createdAt >= :from)
              AND (:to IS NULL OR p.createdAt < :to)
            """)
    long sumRefund(@Param("eventId") Long eventId, @Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(p.penaltyAmount), 0) FROM Payout p
            WHERE (:eventId IS NULL OR p.registration.event.id = :eventId)
              AND (:from IS NULL OR p.createdAt >= :from)
              AND (:to IS NULL OR p.createdAt < :to)
            """)
    long sumPenalty(@Param("eventId") Long eventId, @Param("from") Instant from, @Param("to") Instant to);
}
