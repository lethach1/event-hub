package com.eventhub.feedback.repo;

import com.eventhub.feedback.entity.Feedback;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    boolean existsByRegistrationId(Long registrationId);

    Optional<Feedback> findByRegistrationId(Long registrationId);

    @Query("SELECT f.registration.id FROM Feedback f WHERE f.registration.id IN :ids")
    List<Long> findRatedRegistrationIds(@Param("ids") Collection<Long> ids);

    @Query("SELECT f FROM Feedback f WHERE f.registration.event.id = :eventId ORDER BY f.createdAt DESC, f.id DESC")
    Page<Feedback> findByEventId(@Param("eventId") Long eventId, Pageable pageable);

    @Query("SELECT AVG(f.rating) FROM Feedback f WHERE f.registration.event.id = :eventId")
    Double averageRating(@Param("eventId") Long eventId);

    @Query("SELECT COUNT(f) FROM Feedback f WHERE f.registration.event.id = :eventId")
    long countByEventId(@Param("eventId") Long eventId);
}
