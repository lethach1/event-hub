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
}
