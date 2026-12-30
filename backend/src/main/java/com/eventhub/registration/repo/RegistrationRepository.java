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

/**
 * Quy ước khóa để không deadlock: luôn khóa sự kiện trước, lượt đăng ký sau. Dùng {@link #findEventIdByCode}
 * để biết sự kiện cần khóa mà không nạp entity cũ vào persistence context.
 */
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    boolean existsByUserIdAndEventIdAndActiveSlot(Long userId, Long eventId, Byte activeSlot);

    Optional<Registration> findFirstByUserIdAndEventIdAndActiveSlot(Long userId, Long eventId, Byte activeSlot);

    boolean existsByCode(String code);

    boolean existsByQrToken(String qrToken);

    Optional<Registration> findByCode(String code);

    @Query("SELECT r.event.id FROM Registration r WHERE r.code = :code")
    Optional<Long> findEventIdByCode(@Param("code") String code);

    @Query("SELECT r.event.id FROM Registration r WHERE r.id = :id")
    Optional<Long> findEventIdById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.code = :code")
    Optional<Registration> findByCodeForUpdate(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.id = :id")
    Optional<Registration> findByIdForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.qrToken = :qrToken")
    Optional<Registration> findByQrTokenForUpdate(@Param("qrToken") String qrToken);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM Registration r WHERE r.event.id = :eventId AND r.status IN :statuses ORDER BY r.id")
    List<Registration> findByEventAndStatusForUpdate(@Param("eventId") Long eventId,
                                                     @Param("statuses") Collection<RegistrationStatus> statuses);

    @Query("SELECT r FROM Registration r WHERE r.event.id = :eventId AND r.status = :status")
    List<Registration> findByEventAndStatus(@Param("eventId") Long eventId,
                                            @Param("status") RegistrationStatus status);

    /** BR-08: vào trước được đôn trước. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT r FROM Registration r
            WHERE r.event.id = :eventId
              AND r.status = com.eventhub.registration.entity.RegistrationStatus.WAITLISTED
            ORDER BY r.registeredAt ASC, r.id ASC
            """)
    List<Registration> findWaitlistedFifoForUpdate(@Param("eventId") Long eventId, Pageable pageable);

    @Query("""
            SELECT COUNT(r) FROM Registration r
            WHERE r.event.id = :eventId
              AND r.status = com.eventhub.registration.entity.RegistrationStatus.WAITLISTED
              AND (r.registeredAt < :registeredAt OR (r.registeredAt = :registeredAt AND r.id <= :id))
            """)
    long waitlistPosition(@Param("eventId") Long eventId,
                          @Param("registeredAt") Instant registeredAt,
                          @Param("id") Long id);

    long countByEventIdAndStatus(Long eventId, RegistrationStatus status);

    long countByStatus(RegistrationStatus status);

    long countByEventId(Long eventId);

    /** BR-03: số chỗ đã dùng = PendingPayment + Confirmed + CheckedIn. */
    @Query("SELECT COUNT(r) FROM Registration r WHERE r.event.id = :eventId AND r.status IN :statuses")
    long countByEventAndStatuses(@Param("eventId") Long eventId,
                                 @Param("statuses") Collection<RegistrationStatus> statuses);

    default long countSeatsUsed(Long eventId) {
        return countByEventAndStatuses(eventId, RegistrationStatus.SEAT_HOLDING);
    }

    @Query("""
            SELECT r.event.id AS eventId, COUNT(r) AS total FROM Registration r
            WHERE r.event.id IN :eventIds AND r.status IN :statuses GROUP BY r.event.id
            """)
    List<EventCount> countByEvents(@Param("eventIds") Collection<Long> eventIds,
                                   @Param("statuses") Collection<RegistrationStatus> statuses);

    @Query("SELECT r.status AS status, COUNT(r) AS total FROM Registration r WHERE r.event.id = :eventId GROUP BY r.status")
    List<StatusCount> countStatusesByEvent(@Param("eventId") Long eventId);

    @Query("""
            SELECT COUNT(r) FROM Registration r
            WHERE r.status IN :statuses
              AND (:from IS NULL OR r.registeredAt >= :from)
              AND (:to IS NULL OR r.registeredAt < :to)
            """)
    long countRegisteredBetween(@Param("statuses") Collection<RegistrationStatus> statuses,
                                @Param("from") Instant from, @Param("to") Instant to);

    /** Dùng cho tỷ lệ check-in: chỉ tính sự kiện đã Completed (UC-22). */
    @Query("""
            SELECT COUNT(r) FROM Registration r
            WHERE r.status = :status
              AND r.event.status = com.eventhub.event.entity.EventStatus.COMPLETED
              AND (:from IS NULL OR r.event.startAt >= :from)
              AND (:to IS NULL OR r.event.startAt < :to)
            """)
    long countInCompletedEvents(@Param("status") RegistrationStatus status,
                                @Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            SELECT r FROM Registration r
            WHERE r.user.id = :userId AND r.status IN :statuses
            """)
    Page<Registration> findByUserAndStatuses(@Param("userId") Long userId,
                                             @Param("statuses") Collection<RegistrationStatus> statuses,
                                             Pageable pageable);

    @Query("""
            SELECT r FROM Registration r
            WHERE r.status IN :statuses
              AND (:eventId IS NULL OR r.event.id = :eventId)
              AND (:pattern IS NULL
                   OR LOWER(r.code) LIKE :pattern ESCAPE '!'
                   OR LOWER(r.user.fullName) LIKE :pattern ESCAPE '!'
                   OR LOWER(r.user.email) LIKE :pattern ESCAPE '!'
                   OR r.user.phone LIKE :pattern ESCAPE '!')
            """)
    Page<Registration> search(@Param("statuses") Collection<RegistrationStatus> statuses,
                              @Param("eventId") Long eventId,
                              @Param("pattern") String pattern,
                              Pageable pageable);

    @Query("""
            SELECT r.id FROM Registration r
            WHERE r.status = com.eventhub.registration.entity.RegistrationStatus.PENDING_PAYMENT
              AND r.holdExpiresAt <= :now
            ORDER BY r.holdExpiresAt
            """)
    List<Long> findExpiredHoldIds(@Param("now") Instant now);

    @Query("""
            SELECT DISTINCT r.event.id FROM Registration r
            WHERE r.status = com.eventhub.registration.entity.RegistrationStatus.WAITLISTED
              AND r.event.startAt > :now
            """)
    List<Long> findEventIdsWithWaitlist(@Param("now") Instant now);

    /** BR-15: vé còn Confirmed của sự kiện đã Completed. */
    @Query("""
            SELECT r.id FROM Registration r
            WHERE r.status = com.eventhub.registration.entity.RegistrationStatus.CONFIRMED
              AND r.event.status = com.eventhub.event.entity.EventStatus.COMPLETED
            """)
    List<Long> findNoShowIds();

    /** Vé Confirmed của sự kiện chưa bắt đầu, có bật nhắc lịch, trong khoảng xa nhất có thể đặt mốc nhắc (168 giờ). */
    @Query("""
            SELECT r FROM Registration r JOIN FETCH r.event e
            WHERE r.status = com.eventhub.registration.entity.RegistrationStatus.CONFIRMED
              AND e.reminderEnabled = TRUE
              AND e.status IN (com.eventhub.event.entity.EventStatus.PUBLISHED,
                               com.eventhub.event.entity.EventStatus.HIDDEN)
              AND e.startAt > :now AND e.startAt <= :horizon
            """)
    List<Registration> findReminderCandidates(@Param("now") Instant now, @Param("horizon") Instant horizon);

    interface EventCount {
        Long getEventId();

        long getTotal();
    }

    interface StatusCount {
        RegistrationStatus getStatus();

        long getTotal();
    }
}
