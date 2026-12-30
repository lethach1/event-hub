package com.eventhub.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    /**
     * @return relative path stored in DB (e.g. covers/uuid.jpg), served under /files/**
     */
    String storeCover(MultipartFile file);

    /**
     * Nhân bản ảnh thành file riêng để xóa hoặc đổi ảnh của sự kiện này không ảnh hưởng sự kiện kia.
     *
     * @return đường dẫn ảnh mới, hoặc null nếu không có ảnh nguồn
     */
    String copyCover(String relativePath);

    void deleteIfExists(String relativePath);
}
