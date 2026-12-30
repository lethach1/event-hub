package com.eventhub.reputation;

import com.eventhub.common.audit.AuditAction;
import com.eventhub.common.audit.AuditService;
import com.eventhub.common.util.TimeUtils;
import com.eventhub.notification.NotificationService;
import com.eventhub.registration.entity.Registration;
import com.eventhub.reputation.entity.ReputationLog;
import com.eventhub.reputation.repo.ReputationLogRepository;
import com.eventhub.scheduler.NoShowHandler;
import com.eventhub.user.entity.User;
import com.eventhub.user.repo.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ReputationNoShowHandler implements NoShowHandler {

    private static final int NOSHOW_LIMIT = 3;
    private static final int WINDOW_DAYS = 90;
    private static final int BLOCK_DAYS = 30;

    private final UserRepository userRepository;
    private final ReputationLogRepository reputationLogRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;
    private final Clock appClock;

    @Override
    @Transactional
    public void onNoShow(Registration registration) {
        var event = registration.getEvent();
        boolean free = event.getTicketPrice() == null || event.getTicketPrice() == 0;
        if (!free || !Boolean.TRUE.equals(event.getNoshowPenaltyEnabled())) {
            return;
        }

        User user = userRepository.findByIdForUpdate(registration.getUser().getId()).orElseThrow();
        user.setReputationPoint(user.getReputationPoint() - 1);

        ReputationLog entry = new ReputationLog();
        entry.setUserId(user.getId());
        entry.setRegistrationId(registration.getId());
        entry.setPointChange(-1);
        entry.setReason("NOSHOW:" + registration.getCode());
        reputationLogRepository.saveAndFlush(entry);

        Instant since = Instant.now(appClock).minus(WINDOW_DAYS, ChronoUnit.DAYS);
        long noShows = reputationLogRepository.countNoShowPenaltiesSince(user.getId(), since);
        if (noShows >= NOSHOW_LIMIT) {
            LocalDate previous = user.getBlockedUntil();
            LocalDate until = TimeUtils.today(appClock).plusDays(BLOCK_DAYS);
            user.setBlockedUntil(until);
            auditService.record(AuditAction.BLOCK_REGISTRATION, "USER", user.getId(),
                    Collections.singletonMap("blockedUntil", previous), Map.of("blockedUntil", until));
            notificationService.registrationBlocked(user, registration, noShows, until);
        }
        userRepository.save(user);
    }
}
