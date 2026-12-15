package com.eventhub.config;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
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

    @Bean
    public Clock appClock() {
        return Clock.system(ZoneId.of(appProperties.getTimezone()));
    }
}
