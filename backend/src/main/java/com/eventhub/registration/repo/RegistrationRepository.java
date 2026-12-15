package com.eventhub.registration.repo;

import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    boolean existsByUserIdAndEventIdAndActiveSlot(Long userId, Long eventId, Byte activeSlot);

    boolean existsByCode(String code);

    boolean existsByQrToken(String qrToken);

    Optional<Registration> findByCode(String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.code = :code")
    Optional<Registration> findByCodeForUpdate(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.id = :id")
    Optional<Registration> findByIdForUpdate(@Param("id") Long id);

    Optional<Registration> findByQrToken(String qrToken);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.qrToken = :qrToken")
    Optional<Registration> findByQrTokenForUpdate(@Param("qrToken") String qrToken);

    long countByEventIdAndStatus(Long eventId, RegistrationStatus status);

    long countByStatus(RegistrationStatus status);

    Page<Registration> findByUserIdAndStatusIn(Long userId, Collection<RegistrationStatus> statuses, Pageable pageable);

    Page<Registration> findByUserId(Long userId, Pageable pageable);

    @Query("""
            SELECT r FROM Registration r
            WHERE r.event.id = :eventId AND r.status = com.eventhub.registration.entity.RegistrationStatus.WAITLISTED
            ORDER BY r.registeredAt ASC
            """)
    List<Registration> findWaitlistedFifo(@Param("eventId") Long eventId);

    @Query(value = """
            SELECT COUNT(*) FROM registrations
            WHERE event_id = :eventId
              AND status IN ('PENDING_PAYMENT','CONFIRMED','CHECKED_IN')
            """, nativeQuery = true)
    long countSeatsUsed(@Param("eventId") Long eventId);

    @Query("""
            SELECT r FROM Registration r
            WHERE r.status = :status
              AND (:q IS NULL OR :q = ''
                   OR LOWER(r.code) LIKE LOWER(CONCAT(:q, '%'))
                   OR LOWER(r.user.email) LIKE LOWER(CONCAT(:q, '%'))
                   OR r.user.phone LIKE CONCAT(:q, '%'))
            """)
    Page<Registration> searchByStatus(@Param("status") RegistrationStatus status,
                                      @Param("q") String q,
                                      Pageable pageable);

    @Query("""
            SELECT r FROM Registration r
            WHERE r.status = com.eventhub.registration.entity.RegistrationStatus.PENDING_PAYMENT
              AND r.holdExpiresAt IS NOT NULL AND r.holdExpiresAt < :now
            """)
    List<Registration> findExpiredHolds(@Param("now") Instant now);

    @Query("""
            SELECT r FROM Registration r
            WHERE r.event.id = :eventId
              AND r.status = com.eventhub.registration.entity.RegistrationStatus.CONFIRMED
            """)
    List<Registration> findConfirmedByEventId(@Param("eventId") Long eventId);

    @Query("""
            SELECT DISTINCT r.event.id FROM Registration r
            WHERE r.status = com.eventhub.registration.entity.RegistrationStatus.WAITLISTED
            """)
    List<Long> findEventIdsWithWaitlist();

    Page<Registration> findByEventId(Long eventId, Pageable pageable);

    List<Registration> findByEventIdAndStatusIn(Long eventId, Collection<RegistrationStatus> statuses);

    @Query("""
            SELECT r FROM Registration r
            JOIN r.event e
            WHERE r.status = com.eventhub.registration.entity.RegistrationStatus.CONFIRMED
              AND e.reminderEnabled = TRUE
              AND e.status IN (com.eventhub.event.entity.EventStatus.PUBLISHED, com.eventhub.event.entity.EventStatus.ONGOING)
            """)
    List<Registration> findConfirmedForReminder();
}
