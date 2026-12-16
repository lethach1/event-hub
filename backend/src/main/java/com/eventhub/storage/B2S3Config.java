package com.eventhub.storage;

import com.eventhub.config.AppProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

@Configuration
@ConditionalOnProperty(name = "app.upload.provider", havingValue = "b2")
public class B2S3Config {

    @Bean(destroyMethod = "close")
    S3Client b2S3Client(AppProperties appProperties) {
        AppProperties.B2 b2 = appProperties.getUpload().getB2();
        require(b2.getEndpoint(), "app.upload.b2.endpoint");
        require(b2.getRegion(), "app.upload.b2.region");
        require(b2.getBucket(), "app.upload.b2.bucket");
        require(b2.getKeyId(), "app.upload.b2.key-id");
        require(b2.getApplicationKey(), "app.upload.b2.application-key");

        return S3Client.builder()
                .endpointOverride(URI.create(b2.getEndpoint().trim()))
                .region(Region.of(b2.getRegion().trim()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(b2.getKeyId().trim(), b2.getApplicationKey().trim())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                // AWS SDK default checksums break many S3-compatible providers including B2
                .requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
                .responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
                .build();
    }

    private static void require(String value, String name) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalStateException("Missing required property: " + name);
        }
    }
}
