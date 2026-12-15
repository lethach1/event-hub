package com.eventhub.common.code;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;

public abstract class AbstractCodeGenerator {

    protected static final SecureRandom RANDOM = new SecureRandom();
    protected static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    protected static final DateTimeFormatter YYMMDD = DateTimeFormatter.ofPattern("yyMMdd");
    protected static final DateTimeFormatter YYYYMMDD = DateTimeFormatter.ofPattern("yyyyMMdd");

    protected final Clock clock;

    protected AbstractCodeGenerator(Clock clock) {
        this.clock = clock;
    }

    protected LocalDate today() {
        return LocalDate.now(clock.withZone(ZONE));
    }

    protected String randomHex(int byteLength) {
        byte[] bytes = new byte[byteLength];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().withUpperCase().formatHex(bytes);
    }
}
