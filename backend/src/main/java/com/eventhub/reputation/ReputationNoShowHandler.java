package com.eventhub.reputation;

import com.eventhub.notification.EmailService;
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
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class ReputationNoShowHandler implements NoShowHandler {

    private final UserRepository userRepository;
    private final ReputationLogRepository reputationLogRepository;
    private final EmailService emailService;
    private final Clock appClock;

    @Override
    @Transactional
    public void onNoShow(Registration registration) {
        var event = registration.getEvent();
        boolean free = event.getTicketPrice() == null || event.getTicketPrice() == 0;
        if (!free || !Boolean.TRUE.equals(event.getNoshowPenaltyEnabled())) {
            return;
        }

        User user = userRepository.findById(registration.getUser().getId()).orElse(null);
        if (user == null) {
            return;
        }

        int points = user.getReputationPoint() == null ? 0 : user.getReputationPoint();
        user.setReputationPoint(points - 1);

        ReputationLog log = new ReputationLog();
        log.setUserId(user.getId());
        log.setRegistrationId(registration.getId());
        log.setPointChange(-1);
        log.setReason("NOSHOW:" + registration.getCode());
        reputationLogRepository.save(log);

        Instant since = Instant.now(appClock).minus(90, ChronoUnit.DAYS);
        long noshows = reputationLogRepository.countNoShowPenaltiesSince(user.getId(), since);
        if (noshows >= 3) {
            LocalDate today = LocalDate.now(appClock.withZone(ZoneId.of("Asia/Ho_Chi_Minh")));
            user.setBlockedUntil(today.plusDays(30));
        }
        userRepository.save(user);

        emailService.sendNoShowPenalty(
                user.getEmail(),
                registration.getCode(),
                event.getTitle(),
                user.getReputationPoint());
    }
}
