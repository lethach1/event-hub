package com.eventhub.storage;

import com.eventhub.common.exception.FieldValidationException;
import com.eventhub.common.validation.ValidationRules;
import com.eventhub.config.AppProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class LocalStorageService implements StorageService {

    private static final long MAX_BYTES = 2L * 1024 * 1024;

    private final AppProperties appProperties;
    private Path root;

    @PostConstruct
    void init() throws IOException {
        root = Path.of(appProperties.getUpload().getDir()).toAbsolutePath().normalize();
        Files.createDirectories(root.resolve("covers"));
    }

    @Override
    public String storeCover(MultipartFile file) {
        if (file == null || file.isEmpty() || file.getSize() >= MAX_BYTES) {
            throw invalidCover();
        }
        try {
            byte[] content = file.getBytes();
            return write(content, detectExtension(content));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to store cover", e);
        }
    }

    @Override
    public String copyCover(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return null;
        }
        Path source = root.resolve(relativePath).normalize();
        if (!source.startsWith(root) || !Files.isRegularFile(source)) {
            return null;
        }
        try {
            byte[] content = Files.readAllBytes(source);
            return write(content, detectExtension(content));
        } catch (IOException e) {
            throw new IllegalStateException("Failed to copy cover", e);
        } catch (FieldValidationException e) {
            // Ảnh cũ định dạng webp/gif từ trước khi siết quy tắc: không nhân bản
            return null;
        }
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

    private String write(byte[] content, String extension) throws IOException {
        String relative = "covers/" + UUID.randomUUID() + extension;
        Files.write(root.resolve(relative), content);
        return relative;
    }

    /** Nhận dạng theo nội dung file; không tin tên file và content-type do trình duyệt gửi. */
    private static String detectExtension(byte[] content) {
        if (startsWith(content, 0xFF, 0xD8, 0xFF)) {
            return ".jpg";
        }
        if (startsWith(content, 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A)) {
            return ".png";
        }
        throw invalidCover();
    }

    private static boolean startsWith(byte[] content, int... signature) {
        if (content.length < signature.length) {
            return false;
        }
        for (int i = 0; i < signature.length; i++) {
            if ((content[i] & 0xFF) != signature[i]) {
                return false;
            }
        }
        return true;
    }

    private static FieldValidationException invalidCover() {
        return new FieldValidationException("file", ValidationRules.COVER_MESSAGE);
    }
}
