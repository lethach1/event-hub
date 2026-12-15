package com.eventhub.storage;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {

    /**
     * @return relative path stored in DB (e.g. covers/uuid.jpg), served under /files/**
     */
    String storeCover(MultipartFile file);

    void deleteIfExists(String relativePath);
}
