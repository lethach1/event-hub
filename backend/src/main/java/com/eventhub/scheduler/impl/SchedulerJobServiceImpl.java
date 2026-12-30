package com.eventhub.scheduler.impl;

import com.eventhub.event.entity.EventStatus;
import com.eventhub.event.repo.EventRepository;
import com.eventhub.notification.EmailDispatcher;
import com.eventhub.notification.EmailMessage;
import com.eventhub.registration.repo.RegistrationRepository;
import com.eventhub.scheduler.SchedulerJobService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.ToIntFunction;

/** UC-25: chạy lần lượt 5 việc. Khóa trong JVM để lịch tự động và lệnh chạy tay không chồng nhau. */
@Slf4j
@Service
@RequiredArgsConstructor
public class SchedulerJobServiceImpl implements SchedulerJobService {

    private final RegistrationRepository registrationRepository;
    private final EventRepository eventRepository;
    private final JobTasks tasks;
    private final EmailDispatcher emailDispatcher;
    private final Clock appClock;

    private final ReentrantLock runLock = new ReentrantLock();

    @Override
    public Map<String, Integer> runAll() {
        runLock.lock();
        try {
            return new Run().execute();
        } finally {
            runLock.unlock();
        }
    }

    private final class Run {

        private int errors;

        Map<String, Integer> execute() {
            Instant now = Instant.now(appClock);
            int[] promoted = {0};
            int expired = each("hết hạn giữ chỗ", registrationRepository.findExpiredHoldIds(now), id -> {
                int count = tasks.expireHold(id, now);
                promoted[0] += Math.max(count, 0);
                return count >= 0 ? 1 : 0;
            });
            promoted[0] += each("đôn danh sách chờ",
                    registrationRepository.findEventIdsWithWaitlist(now), tasks::promoteWaitlist);
            int started = each("bắt đầu sự kiện",
                    eventRepository.findIdsToStart(now),
                    id -> tasks.transitionEvent(id, EventStatus.PUBLISHED, EventStatus.ONGOING, now) ? 1 : 0);
            int completed = complete(EventStatus.ONGOING, now) + complete(EventStatus.HIDDEN, now);
            int noShows = each("đánh dấu vắng mặt",
                    registrationRepository.findNoShowIds(), id -> tasks.markNoShow(id) ? 1 : 0);
            int reminders = 0;
            for (EmailMessage message : tasks.dueReminders(now)) {
                reminders += emailDispatcher.dispatch(message) ? 1 : 0;
            }

            Map<String, Integer> result = new LinkedHashMap<>();
            result.put("expiredHolds", expired);
            result.put("promotedWaitlist", promoted[0]);
            result.put("eventsStarted", started);
            result.put("eventsCompleted", completed);
            result.put("noShows", noShows);
            result.put("reminders", reminders);
            result.put("errors", errors);
            log.info("Scheduler run: {}", result);
            return result;
        }

        private int complete(EventStatus from, Instant now) {
            return each("kết thúc sự kiện", eventRepository.findIdsToComplete(from, now),
                    id -> tasks.transitionEvent(id, from, EventStatus.COMPLETED, now) ? 1 : 0);
        }

        private int each(String name, List<Long> ids, ToIntFunction<Long> task) {
            int count = 0;
            for (Long id : ids) {
                try {
                    count += task.applyAsInt(id);
                } catch (RuntimeException ex) {
                    errors++;
                    log.error("Tác vụ '{}' lỗi với id={}, bỏ qua và chạy tiếp", name, id, ex);
                }
            }
            return count;
        }
    }
}
