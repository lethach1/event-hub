package com.eventhub.cashier.repo;

import com.eventhub.cashier.entity.Payout;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface PayoutRepository extends JpaRepository<Payout, Long> {

    boolean existsByRegistrationId(Long registrationId);

    Optional<Payout> findByRegistrationId(Long registrationId);

    Optional<Payout> findByCode(String code);

    @Query("""
            SELECT p FROM Payout p
            WHERE (:from IS NULL OR p.createdAt >= :from)
              AND (:to IS NULL OR p.createdAt < :to)
            """)
    Page<Payout> findLedger(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(p.refundAmount), 0) FROM Payout p
            WHERE (:from IS NULL OR p.createdAt >= :from)
              AND (:to IS NULL OR p.createdAt < :to)
            """)
    long sumRefundBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(p.penaltyAmount), 0) FROM Payout p
            WHERE (:from IS NULL OR p.createdAt >= :from)
              AND (:to IS NULL OR p.createdAt < :to)
            """)
    long sumPenaltyBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(p.refundAmount), 0) FROM Payout p
            WHERE p.registration.event.id = :eventId
            """)
    long sumRefundByEventId(@Param("eventId") Long eventId);

    @Query("""
            SELECT COALESCE(SUM(p.penaltyAmount), 0) FROM Payout p
            WHERE p.registration.event.id = :eventId
            """)
    long sumPenaltyByEventId(@Param("eventId") Long eventId);
}
