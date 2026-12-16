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
    public static class Upload {
        /** local | b2 */
        private String provider = "local";
        private String dir = "uploads";
        private final B2 b2 = new B2();
    }

    @Getter
    @Setter
    public static class B2 {
        /** e.g. https://s3.us-west-004.backblazeb2.com */
        private String endpoint;
        /** Region embedded in the endpoint, e.g. us-west-004 */
        private String region;
        private String bucket;
        /** Application Key ID (not the Master Application Key) */
        private String keyId;
        private String applicationKey;
    }
}
