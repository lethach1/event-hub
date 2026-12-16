package com.eventhub.storage;

import com.eventhub.config.AppProperties;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.S3Exception;

@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.upload.provider", havingValue = "b2")
public class B2FileController {

    private final S3Client s3Client;
    private final AppProperties appProperties;

    @GetMapping("/files/**")
    public ResponseEntity<InputStreamResource> getFile(HttpServletRequest request) {
        String key = extractKey(request.getRequestURI(), request.getContextPath());
        if (!StringUtils.hasText(key) || key.contains("..")) {
            return ResponseEntity.notFound().build();
        }

        String bucket = appProperties.getUpload().getB2().getBucket();
        try {
            ResponseInputStream<GetObjectResponse> object = s3Client.getObject(GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build());
            GetObjectResponse meta = object.response();
            MediaType mediaType = MediaType.APPLICATION_OCTET_STREAM;
            if (StringUtils.hasText(meta.contentType())) {
                mediaType = MediaType.parseMediaType(meta.contentType());
            }
            ResponseEntity.BodyBuilder builder = ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CACHE_CONTROL, "public, max-age=86400");
            if (meta.contentLength() != null && meta.contentLength() >= 0) {
                builder.contentLength(meta.contentLength());
            }
            return builder.body(new InputStreamResource(object));
        } catch (NoSuchKeyException e) {
            return ResponseEntity.notFound().build();
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    private static String extractKey(String uri, String contextPath) {
        String path = uri;
        if (StringUtils.hasText(contextPath) && path.startsWith(contextPath)) {
            path = path.substring(contextPath.length());
        }
        String prefix = "/files/";
        int idx = path.indexOf(prefix);
        if (idx < 0) {
            return null;
        }
        return path.substring(idx + prefix.length()).replace('\\', '/');
    }
}
