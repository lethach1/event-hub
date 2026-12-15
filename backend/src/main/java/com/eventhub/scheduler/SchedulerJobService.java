package com.eventhub.scheduler;

import java.util.Map;

public interface SchedulerJobService {

    Map<String, Integer> runAll();
}
