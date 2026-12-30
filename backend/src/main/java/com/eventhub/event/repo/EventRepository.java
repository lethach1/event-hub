package com.eventhub.event.repo;

import com.eventhub.cashier.vo.LedgerEventVO;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long>, JpaSpecificationExecutor<Event> {

    String REGISTRATION_OPEN = """
             e.status = com.eventhub.event.entity.EventStatus.PUBLISHED
              AND (e.registerOpenAt IS NULL OR e.registerOpenAt <= :now)
              AND COALESCE(e.registerCloseAt, e.startAt) > :now
            """;

    String SEATS_USED = """
             (SELECT COUNT(r) FROM Registration r WHERE r.event = e AND r.status IN (
                com.eventhub.registration.entity.RegistrationStatus.PENDING_PAYMENT,
                com.eventhub.registration.entity.RegistrationStatus.CONFIRMED,
                com.eventhub.registration.entity.RegistrationStatus.CHECKED_IN))
            """;

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForUpdate(@Param("id") Long id);

    /**
     * Khóa chia sẻ, dùng trước khi khóa một lượt đăng ký mà không sửa sự kiện (quét vé, thu tiền, hoàn tiền).
     * Mọi nơi đều khóa sự kiện trước, lượt đăng ký sau; làm ngược lại sẽ deadlock với lúc Admin hủy hoặc sửa sự kiện.
     */
    @Lock(LockModeType.PESSIMISTIC_READ)
    @Query("SELECT e FROM Event e WHERE e.id = :id")
    Optional<Event> findByIdForShare(@Param("id") Long id);

    /** UC-05: Published, còn trong hạn đăng ký, sắp diễn ra gần nhất. */
    @Query("SELECT e FROM Event e WHERE" + REGISTRATION_OPEN + " ORDER BY e.startAt, e.id")
    List<Event> findUpcomingOpen(@Param("now") Instant now, Pageable pageable);

    /** UC-05: còn ít chỗ nhất nhưng chưa hết chỗ. */
    @Query("SELECT e FROM Event e WHERE" + REGISTRATION_OPEN
            + " AND e.capacity > " + SEATS_USED
            + " ORDER BY e.capacity - " + SEATS_USED + ", e.startAt, e.id")
    List<Event> findFewestSeatsOpen(@Param("now") Instant now, Pageable pageable);

    @Query("SELECT COUNT(e) FROM Event e WHERE" + REGISTRATION_OPEN)
    long countRegistrationOpen(@Param("now") Instant now);

    @Query("""
            SELECT e FROM Event e
            WHERE e.status = com.eventhub.event.entity.EventStatus.PUBLISHED AND e.startAt > :now
            ORDER BY e.startAt, e.id
            """)
    List<Event> findUpcomingPublished(@Param("now") Instant now, Pageable pageable);

    @Query("""
            SELECT COUNT(e) FROM Event e
            WHERE e.status IN :statuses
              AND (:from IS NULL OR e.startAt >= :from)
              AND (:to IS NULL OR e.startAt < :to)
            """)
    long countStartingBetween(@Param("statuses") Collection<EventStatus> statuses,
                              @Param("from") Instant from, @Param("to") Instant to);

    long countByStatusIn(Collection<EventStatus> statuses);

    @Query("SELECT e FROM Event e WHERE e.status IN :statuses AND e.endAt >= :now ORDER BY e.startAt, e.id")
    List<Event> findNotEnded(@Param("statuses") Collection<EventStatus> statuses, @Param("now") Instant now);

    @Query("""
            SELECT e.id FROM Event e
            WHERE e.status = com.eventhub.event.entity.EventStatus.PUBLISHED AND e.startAt <= :now
            """)
    List<Long> findIdsToStart(@Param("now") Instant now);

    @Query("""
            SELECT e.id FROM Event e WHERE e.status = :status AND e.endAt <= :now
            """)
    List<Long> findIdsToComplete(@Param("status") EventStatus status, @Param("now") Instant now);

    @Query("""
            SELECT new com.eventhub.cashier.vo.LedgerEventVO(e.id, e.title) FROM Event e
            WHERE e.ticketPrice > 0 AND e.status <> com.eventhub.event.entity.EventStatus.DRAFT
            ORDER BY e.startAt DESC, e.id DESC
            """)
    List<LedgerEventVO> findPaidEventOptions();
}
