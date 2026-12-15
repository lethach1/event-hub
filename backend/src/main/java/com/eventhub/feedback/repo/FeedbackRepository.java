package com.eventhub.feedback.repo;

import com.eventhub.feedback.entity.Feedback;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FeedbackRepository extends JpaRepository<Feedback, Long> {

    boolean existsByRegistrationId(Long registrationId);
}
