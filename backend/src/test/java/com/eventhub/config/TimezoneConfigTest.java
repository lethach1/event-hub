package com.eventhub.config;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class TimezoneConfigTest {

    /** Cột thời gian là DATETIME(3): giờ mịn hơn mili giây bị MySQL làm tròn, gây sai thứ tự danh sách chờ. */
    @Test
    void clockHasMillisecondPrecision() {
        Clock clock = new TimezoneConfig(new AppProperties()).appClock();
        for (int i = 0; i < 1000; i++) {
            assertThat(Instant.now(clock).getNano() % 1_000_000).isZero();
        }
    }
}
