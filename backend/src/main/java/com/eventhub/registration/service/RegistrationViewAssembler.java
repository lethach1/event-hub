package com.eventhub.registration.service;

import com.eventhub.cashier.entity.Payout;
import com.eventhub.cashier.entity.Receipt;
import com.eventhub.cashier.repo.PayoutRepository;
import com.eventhub.cashier.repo.ReceiptRepository;
import com.eventhub.event.entity.Event;
import com.eventhub.event.entity.EventStatus;
import com.eventhub.feedback.entity.Feedback;
import com.eventhub.feedback.repo.FeedbackRepository;
import com.eventhub.feedback.service.FeedbackPolicy;
import com.eventhub.registration.entity.Registration;
import com.eventhub.registration.entity.RegistrationStatus;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.registration.vo.RegistrationDetailVO;
import com.eventhub.registration.vo.RegistrationListVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Dựng dữ liệu hiển thị vé theo bảng trạng thái UC-09. */
@Component
@RequiredArgsConstructor
public class RegistrationViewAssembler {

    private final RegistrationRepository registrationRepository;
    private final ReceiptRepository receiptRepository;
    private final PayoutRepository payoutRepository;
    private final FeedbackRepository feedbackRepository;
    private final SelfCancelPolicy selfCancelPolicy;
    private final FeedbackPolicy feedbackPolicy;
    private final Clock appClock;

    public List<RegistrationListVO> toList(List<Registration> registrations) {
        Instant now = Instant.now(appClock);
        List<Long> ids = registrations.stream().map(Registration::getId).toList();
        Set<Long> rated = ids.isEmpty() ? Set.of() : new HashSet<>(feedbackRepository.findRatedRegistrationIds(ids));
        return registrations.stream().map(r -> RegistrationListVO.builder()
                .id(r.getId())
                .code(r.getCode())
                .eventId(r.getEvent().getId())
                .eventTitle(r.getEvent().getTitle())
                .eventStartAt(r.getEvent().getStartAt())
                .eventEndAt(r.getEvent().getEndAt())
                .status(r.getStatus())
                .amountDue(r.getAmountDue())
                .registeredAt(r.getRegisteredAt())
                .holdExpiresAt(r.getHoldExpiresAt())
                .canCancel(selfCancelPolicy.canCancel(r, now))
                .canFeedback(!rated.contains(r.getId()) && feedbackPolicy.isOpen(r, now))
                .build()).toList();
    }

    public RegistrationDetailVO toDetail(Registration r) {
        Instant now = Instant.now(appClock);
        Event event = r.getEvent();
        Receipt receipt = receiptRepository.findByRegistrationId(r.getId()).orElse(null);
        Payout payout = payoutRepository.findByRegistrationId(r.getId()).orElse(null);
        Feedback feedback = feedbackRepository.findByRegistrationId(r.getId()).orElse(null);
        RegistrationDetailVO.RegistrationDetailVOBuilder vo = RegistrationDetailVO.builder()
                .id(r.getId())
                .code(r.getCode())
                .qrToken(r.getStatus() == RegistrationStatus.CONFIRMED ? r.getQrToken() : null)
                .eventId(event.getId())
                .eventTitle(event.getTitle())
                .eventStatus(event.getStatus())
                .eventPageVisible(event.getStatus() != EventStatus.HIDDEN && !event.getUnlisted())
                .eventFormat(event.getFormat())
                .eventStartAt(event.getStartAt())
                .eventEndAt(event.getEndAt())
                .eventLocation(event.getLocation())
                .eventOnlineLink(event.getOnlineLink())
                .ticketPrice(event.getTicketPrice())
                .status(r.getStatus())
                .amountDue(r.getAmountDue())
                .holdExpiresAt(r.getHoldExpiresAt())
                .registeredAt(r.getRegisteredAt())
                .checkedInAt(r.getCheckedInAt())
                .cancelReason(r.getCancelReason())
                .cancelledByOrganizer(r.getCancelledBy() == null ? null
                        : !r.getCancelledBy().equals(r.getUser().getId()))
                .updatedAt(r.getUpdatedAt())
                .createdAt(r.getCreatedAt())
                .canCancel(selfCancelPolicy.canCancel(r, now))
                .cancelDeadline(Boolean.TRUE.equals(event.getSelfCancelEnabled())
                        ? selfCancelPolicy.deadline(event) : null)
                .canFeedback(feedback == null && feedbackPolicy.isOpen(r, now));
        if (r.getStatus() == RegistrationStatus.WAITLISTED) {
            vo.waitlistPosition(position(r));
        }
        if (receipt != null) {
            vo.receiptCode(receipt.getCode()).amountReceived(receipt.getAmount());
        }
        if (payout != null) {
            vo.payoutCode(payout.getCode()).penaltyAmount(payout.getPenaltyAmount())
                    .penaltyReason(payout.getPenaltyReason()).refundAmount(payout.getRefundAmount());
        }
        if (feedback != null) {
            vo.feedbackRating(feedback.getRating().intValue()).feedbackComment(feedback.getComment());
        }
        return vo.build();
    }

    public long position(Registration r) {
        return registrationRepository.waitlistPosition(r.getEvent().getId(), r.getRegisteredAt(), r.getId());
    }
}
