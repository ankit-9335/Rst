package com.dalchini.storage.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Slf4j
@Service
@Profile("!prod")
public class MockCloudinaryStorageService implements StorageService {

    @Override
    public String uploadImage(MultipartFile file, String folder) {
        log.info("Mock upload: file {} to folder {}", file.getOriginalFilename(), folder);
        // Return a dummy Cloudinary-like public ID or URL
        return folder + "/mock_" + UUID.randomUUID().toString();
    }

    @Override
    public void deleteImage(String publicId) {
        log.info("Mock delete: image with publicId {}", publicId);
        // Do nothing in mock
    }
}
