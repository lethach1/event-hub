package com.eventhub.event.repo;

import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") Long id);

    List<Event> findTop12ByStatusInAndStartAtGreaterThanEqualOrderByStartAtAsc(
            Collection<EventStatus> statuses, Instant from);

    Page<Event> findByStatusIn(Collection<EventStatus> statuses, Pageable pageable);

    List<Event> findByStatusAndStartAtLessThanEqual(EventStatus status, Instant startAt);

    List<Event> findByStatusAndEndAtLessThanEqual(EventStatus status, Instant endAt);

    List<Event> findByStatus(EventStatus status);

    @Query(value = """
            SELECT COUNT(*) FROM registrations
            WHERE event_id = :eventId
              AND status IN ('PENDING_PAYMENT','CONFIRMED','CHECKED_IN')
            """, nativeQuery = true)
    long countSeatsUsed(@Param("eventId") Long eventId);

    @Query(value = "SELECT COUNT(*) FROM registrations WHERE event_id = :eventId", nativeQuery = true)
    long countRegistrations(@Param("eventId") Long eventId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query(value = """
            UPDATE registrations r
            LEFT JOIN receipts rc ON rc.registration_id = r.id
            SET r.status = CASE
                  WHEN r.status = 'CONFIRMED' AND rc.id IS NOT NULL THEN 'REFUND_PENDING'
                  WHEN r.status IN ('WAITLISTED','PENDING_PAYMENT','CONFIRMED') THEN 'CANCELLED'
                  ELSE r.status END,
                r.active_slot = CASE
                  WHEN r.status = 'CONFIRMED' AND rc.id IS NOT NULL THEN 1
                  WHEN r.status IN ('WAITLISTED','PENDING_PAYMENT','CONFIRMED') THEN NULL
                  ELSE r.active_slot END,
                r.cancel_reason = COALESCE(r.cancel_reason, :reason),
                r.updated_at = CURRENT_TIMESTAMP(3)
            WHERE r.event_id = :eventId
              AND r.status IN ('WAITLISTED','PENDING_PAYMENT','CONFIRMED')
            """, nativeQuery = true)
    int cancelOpenRegistrations(@Param("eventId") Long eventId, @Param("reason") String reason);
}
