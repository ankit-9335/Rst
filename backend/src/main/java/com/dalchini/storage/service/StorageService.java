package com.dalchini.storage.service;

import org.springframework.web.multipart.MultipartFile;

public interface StorageService {
    /**
     * Uploads an image to storage and returns the public ID or URL
     */
    String uploadImage(MultipartFile file, String folder);

    /**
     * Deletes an image from storage using its public ID
     */
    void deleteImage(String publicId);
}
