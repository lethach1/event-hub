package com.eventhub.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.Duration;
import java.time.ZoneId;
import java.util.TimeZone;

@Configuration
@RequiredArgsConstructor
public class TimezoneConfig {

    private final AppProperties appProperties;

    @PostConstruct
    public void setDefaultTimezone() {
        TimeZone.setDefault(TimeZone.getTimeZone(appProperties.getTimezone()));
    }

    /** Đúng độ chính xác của cột DATETIME(3); mịn hơn thì MySQL làm tròn và so sánh với dòng vừa lưu bị lệch. */
    @Bean
    public Clock appClock() {
        return Clock.tick(Clock.system(ZoneId.of(appProperties.getTimezone())), Duration.ofMillis(1));
    }
}
