package com.eventhub.storage;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.config.AppProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.io.IOException;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.upload.provider", havingValue = "b2")
public class B2StorageService implements StorageService {

    private final S3Client s3Client;
    private final AppProperties appProperties;

    @Override
    public String storeCover(MultipartFile file) {
        CoverImageRules.validate(file);
        String contentType = CoverImageRules.contentType(file);
        String ext = CoverImageRules.extension(file.getOriginalFilename(), contentType);
        String relative = "covers/" + UUID.randomUUID() + ext;
        String bucket = requireBucket();
        try {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(relative)
                    .contentType(contentType)
                    .contentLength(file.getSize())
                    .build();
            s3Client.putObject(request, RequestBody.fromInputStream(file.getInputStream(), file.getSize()));
        } catch (IOException | S3Exception e) {
            throw new IllegalStateException("Failed to store cover on B2", e);
        }
        return relative;
    }

    @Override
    public void deleteIfExists(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        String key = relativePath.replace('\\', '/').replaceAll("^/+", "");
        if (key.contains("..")) {
            return;
        }
        try {
            s3Client.deleteObject(DeleteObjectRequest.builder()
                    .bucket(requireBucket())
                    .key(key)
                    .build());
        } catch (S3Exception ignored) {
            // best-effort
        }
    }

    private String requireBucket() {
        String bucket = appProperties.getUpload().getB2().getBucket();
        if (!StringUtils.hasText(bucket)) {
            throw new BusinessException(MsgCode.MSG_28);
        }
        return bucket;
    }
}
