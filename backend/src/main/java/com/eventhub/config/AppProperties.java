package com.eventhub.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private String timezone = "Asia/Ho_Chi_Minh";
    private final Jwt jwt = new Jwt();
    private final Cors cors = new Cors();
    private final Upload upload = new Upload();
    private final Mail mail = new Mail();
    private final Scheduler scheduler = new Scheduler();
    /** Địa chỉ giao diện web, dùng để tạo link trong email. */
    private String frontendUrl = "http://localhost:5173";

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long expirationMs = 86_400_000L;
    }

    @Getter
    @Setter
    public static class Cors {
        private List<String> origins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Getter
    @Setter
    public static class Mail {
        private String from = "no-reply@eventhub.local";
    }

    @Getter
    @Setter
    public static class Scheduler {
        /** Tắt lịch chạy tự động (vd khi chạy test); vẫn chạy tay được qua API. */
        private boolean enabled = true;
    }

    @Getter
    @Setter
    public static class Upload {
        private String dir = "uploads";
    }
}
