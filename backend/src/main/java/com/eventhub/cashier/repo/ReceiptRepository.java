package com.eventhub.cashier.repo;

import com.eventhub.cashier.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {

    boolean existsByRegistrationId(Long registrationId);

    Optional<Receipt> findByRegistrationId(Long registrationId);

    List<Receipt> findByRegistrationIdIn(Collection<Long> registrationIds);

    Optional<Receipt> findByCode(String code);

    /** Khoảng thời gian nửa mở: [from, to). */
    @Query("""
            SELECT COALESCE(SUM(r.amount), 0) FROM Receipt r
            WHERE (:eventId IS NULL OR r.registration.event.id = :eventId)
              AND (:from IS NULL OR r.createdAt >= :from)
              AND (:to IS NULL OR r.createdAt < :to)
            """)
    long sumAmount(@Param("eventId") Long eventId, @Param("from") Instant from, @Param("to") Instant to);
}
