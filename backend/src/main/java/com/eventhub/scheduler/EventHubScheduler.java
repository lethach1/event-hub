package com.eventhub.scheduler;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EventHubScheduler {

    private final SchedulerJobService schedulerJobService;

    @Scheduled(fixedDelayString = "300000", initialDelayString = "60000")
    public void everyFiveMinutes() {
        schedulerJobService.runAll();
    }
}
