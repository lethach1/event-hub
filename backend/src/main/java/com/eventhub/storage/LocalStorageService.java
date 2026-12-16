package com.eventhub.storage;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import com.eventhub.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.upload.provider", havingValue = "local", matchIfMissing = true)
public class LocalStorageService implements StorageService {

    private final AppProperties appProperties;
    private Path root;

    @PostConstruct
    void init() throws IOException {
        root = Path.of(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("covers"));
    }

    @Override
    public String storeCover(MultipartFile file) {
        CoverImageRules.validate(file);
        String contentType = CoverImageRules.contentType(file);
        String ext = CoverImageRules.extension(file.getOriginalFilename(), contentType);
        String relative = "covers/" + UUID.randomUUID() + ext;
        Path target = root.resolve(relative).normalize();
        if (!target.startsWith(root)) {
            throw new BusinessException(MsgCode.MSG_28);
        }
        try {
            Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store cover", e);
        }
        return relative.replace('\\', '/');
    }

    @Override
    public void deleteIfExists(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // best-effort
        }
    }
}
