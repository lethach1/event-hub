package com.eventhub.common.util;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

public final class PageUtils {

    public static final int MAX_SIZE = 100;

    private PageUtils() {
    }

    public static PageRequest of(int page, int size, int defaultSize, Sort sort) {
        int safeSize = size > 0 ? Math.min(size, MAX_SIZE) : defaultSize;
        return PageRequest.of(Math.max(page, 0), safeSize, sort);
    }

    /**
     * Mẫu LIKE "chứa chuỗi", đã escape ký tự đại diện bằng {@code !}
     * (câu truy vấn phải khai báo {@code ESCAPE '!'}). Trả về null khi không có từ khóa.
     */
    public static String containsPattern(String q) {
        if (q == null || q.isBlank()) {
            return null;
        }
        String escaped = q.trim().toLowerCase()
                .replace("!", "!!").replace("%", "!%").replace("_", "!_");
        return "%" + escaped + "%";
    }
}
