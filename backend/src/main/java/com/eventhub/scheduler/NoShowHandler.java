package com.eventhub.scheduler;

import com.eventhub.registration.entity.Registration;

/**
 * Hook sau khi đánh dấu NO_SHOW — B7 gắn reputation.
 */
public interface NoShowHandler {

    void onNoShow(Registration registration);
}
