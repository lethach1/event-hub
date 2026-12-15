package com.eventhub.cashier.repo;

import com.eventhub.cashier.entity.Receipt;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    boolean existsByRegistrationId(Long registrationId);

    Optional<Receipt> findByRegistrationId(Long registrationId);

    Optional<Receipt> findByCode(String code);

    @Query("""
            SELECT r FROM Receipt r
            WHERE (:from IS NULL OR r.createdAt >= :from)
              AND (:to IS NULL OR r.createdAt < :to)
            """)
    Page<Receipt> findLedger(@Param("from") Instant from, @Param("to") Instant to, Pageable pageable);

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0) FROM Receipt r
            WHERE (:from IS NULL OR r.createdAt >= :from)
              AND (:to IS NULL OR r.createdAt < :to)
            """)
    long sumAmountBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT COALESCE(SUM(r.amount), 0) FROM Receipt r
            WHERE r.registration.event.id = :eventId
            """)
    long sumAmountByEventId(@Param("eventId") Long eventId);
}
