package com.eventhub.feedback.service.impl;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.exception.NotFoundException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.common.security.EventHubPrincipal;
import com.eventhub.feedback.dto.FeedbackCreateDTO;
import com.eventhub.feedback.entity.Feedback;
import com.eventhub.feedback.repo.FeedbackRepository;
import com.eventhub.feedback.service.FeedbackService;
import com.eventhub.feedback.vo.FeedbackVO;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.user.entity.UserRole;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class FeedbackServiceImpl implements FeedbackService {

    private final FeedbackRepository feedbackRepository;
    private final RegistrationRepository registrationRepository;

    @Override
    @Transactional
    public FeedbackVO submit(String registrationCode, FeedbackCreateDTO dto) {
        EventHubPrincipal principal = (EventHubPrincipal) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        if (principal.getRole() != UserRole.ATTENDEE) {
            throw new BusinessException(MsgCode.MSG_01);
        }

        Registration registration = registrationRepository.findByCode(registrationCode)
                .orElseThrow(() -> new NotFoundException(MsgCode.MSG_15));
        if (!registration.getUser().getId().equals(principal.getUserId())) {
            throw new NotFoundException(MsgCode.MSG_15);
        }
        if (registration.getStatus() != RegistrationStatus.CHECKED_IN) {
            throw new BusinessException(MsgCode.MSG_16);
        }
        if (!Boolean.TRUE.equals(registration.getEvent().getFeedbackEnabled())) {
            throw new BusinessException(MsgCode.MSG_16);
        }
        if (feedbackRepository.existsByRegistrationId(registration.getId())) {
            throw new BusinessException(MsgCode.MSG_17);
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
