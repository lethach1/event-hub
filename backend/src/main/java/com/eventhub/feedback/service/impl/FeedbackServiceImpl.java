package com.eventhub.feedback.service.impl;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.SecurityUtils;
import com.eventhub.feedback.dto.FeedbackCreateDTO;
import com.eventhub.feedback.entity.Feedback;
import com.eventhub.feedback.repo.FeedbackRepository;
import com.eventhub.feedback.service.FeedbackPolicy;
import com.eventhub.feedback.service.FeedbackService;
import com.eventhub.feedback.vo.FeedbackVO;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.repo.RegistrationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final RegistrationRepository registrationRepository;
    private final FeedbackPolicy feedbackPolicy;
    private final Clock appClock;

    @Override
    @Transactional
    public FeedbackVO submit(String registrationCode, FeedbackCreateDTO dto) {
        Registration registration = registrationRepository.findByCodeForUpdate(registrationCode)
                .filter(r -> r.getUser().getId().equals(SecurityUtils.requireCurrentUserId()))
                .orElseThrow(() -> new NotFoundException(MsgCode.REGISTRATION_NOT_FOUND));
        if (feedbackRepository.existsByRegistrationId(registration.getId())) {
            throw new BusinessException(MsgCode.FEEDBACK_EXISTS);
        }
        if (!feedbackPolicy.isOpen(registration, Instant.now(appClock))) {
            throw new BusinessException(MsgCode.FEEDBACK_NOT_ALLOWED);
        }
        Feedback feedback = new Feedback();
        feedback.setRegistration(registration);
        feedback.setRating(dto.getRating().byteValue());
        feedback.setComment(dto.getComment() == null || dto.getComment().isBlank() ? null : dto.getComment().trim());
        Feedback saved = feedbackRepository.save(feedback);
        return FeedbackVO.builder()
                .id(saved.getId())
                .registrationCode(registration.getCode())
                .rating(saved.getRating().intValue())
                .comment(saved.getComment())
                .createdAt(saved.getCreatedAt())
                .build();
    }
}
