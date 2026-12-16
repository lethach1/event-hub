package com.eventhub.storage;

import com.eventhub.common.exception.BusinessException;
import com.eventhub.common.msg.MsgCode;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Set;

final class CoverImageRules {

    private static final Set<String> ALLOWED = Set.of("image/jpeg", "image/png", "image/webp", "image/gif");

    private CoverImageRules() {
    }

    static void validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(MsgCode.MSG_28);
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED.contains(contentType)) {
            throw new BusinessException(MsgCode.MSG_28);
        }
    }

    static String contentType(MultipartFile file) {
        return file.getContentType();
    }

    static String extension(String original, String contentType) {
        String cleaned = StringUtils.cleanPath(original == null ? "" : original);
        int dot = cleaned.lastIndexOf('.');
        if (dot >= 0 && dot < cleaned.length() - 1) {
            return cleaned.substring(dot).toLowerCase();
        }
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> ".jpg";
        };
    }
}
