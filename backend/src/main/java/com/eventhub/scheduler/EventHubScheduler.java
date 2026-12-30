package com.eventhub.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** NFR-09: chạy mỗi 5 phút. */
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.scheduler.enabled", havingValue = "true", matchIfMissing = true)
public class EventHubScheduler {

    private final SchedulerJobService schedulerJobService;

    @Scheduled(fixedDelayString = "300000", initialDelayString = "60000")
    public void everyFiveMinutes() {
        schedulerJobService.runAll();
    }
}
