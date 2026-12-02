package com.dalchini.storage.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import com.dalchini.common.exception.BadRequestException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

/**
 * Production Cloudinary image storage service.
 * Validates file type/size and uploads images over HTTPS via Cloudinary HTTP5 client.
 */
@Slf4j
@Service
@Profile("prod")
public class CloudinaryStorageService implements StorageService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/jpg", "image/png", "image/webp", "image/gif"
    );
    private static final long MAX_FILE_SIZE_BYTES = 8L * 1024 * 1024; // 8MB

    @Value("${app.cloudinary.cloud-name}")
    private String cloudName;

    @Value("${app.cloudinary.api-key}")
    private String apiKey;

    @Value("${app.cloudinary.api-secret}")
    private String apiSecret;

    private Cloudinary cloudinary;
    private boolean enabled = false;

    @PostConstruct
    public void init() {
        if (!StringUtils.hasText(cloudName) || !StringUtils.hasText(apiKey) || !StringUtils.hasText(apiSecret)) {
            log.warn("Cloudinary credentials are not configured; image upload service is starting in disabled mode.");
            this.enabled = false;
            return;
        }
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
        this.enabled = true;
    }

    // Package-private constructor for unit testing
    CloudinaryStorageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
        this.enabled = (cloudinary != null);
    }

    @SuppressWarnings("unused")
    public CloudinaryStorageService() {
    }

    @Override
    public String uploadImage(MultipartFile file, String folder) {
        if (!enabled || cloudinary == null) {
            throw new BadRequestException("Image upload is disabled because Cloudinary credentials are not configured");
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file cannot be empty");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Image file exceeds maximum allowed size of 8MB");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase())) {
            throw new BadRequestException("Unsupported image type. Allowed: JPEG, PNG, WebP, GIF");
        }

        String safeFolder = StringUtils.hasText(folder)
                ? "dalchini/" + folder.replaceAll("[^a-zA-Z0-9/_-]", "")
                : "dalchini/uploads";

        try {
            byte[] bytes = file.getBytes();
            if (!hasValidImageMagicBytes(bytes)) {
                throw new BadRequestException("Invalid image file signature");
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> uploadResult = cloudinary.uploader().upload(
                    bytes,
                    ObjectUtils.asMap(
                            "folder", safeFolder,
                            "resource_type", "image"
                    )
            );
            Object secureUrl = uploadResult.get("secure_url");
            if (secureUrl == null) {
                throw new IllegalStateException("Cloudinary did not return a secure_url");
            }
            return secureUrl.toString();
        } catch (IOException e) {
            log.error("Cloudinary upload failed: {}", e.getMessage(), e);
            throw new BadRequestException("Failed to upload image to storage");
        }
    }

    private boolean hasValidImageMagicBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 4) {
            return false;
        }
        // JPEG: FF D8 FF
        if ((bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF) {
            return true;
        }
        // PNG: 89 50 4E 47
        if ((bytes[0] & 0xFF) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4E && bytes[3] == 0x47) {
            return true;
        }
        // GIF: 47 49 46 38
        if (bytes[0] == 0x47 && bytes[1] == 0x49 && bytes[2] == 0x46 && bytes[3] == 0x38) {
            return true;
        }
        // WebP: RIFF....WEBP
        if (bytes.length >= 12
                && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return true;
        }
        return false;
    }

    @Override
    public void deleteImage(String publicId) {
        if (!StringUtils.hasText(publicId)) {
            return;
        }
        try {
            String resolvedId = extractPublicId(publicId);
            cloudinary.uploader().destroy(resolvedId, ObjectUtils.emptyMap());
        } catch (IOException e) {
            log.warn("Failed to delete image {} from Cloudinary: {}", publicId, e.getMessage());
        }
    }

    private String extractPublicId(String publicIdOrUrl) {
        if (!publicIdOrUrl.startsWith("http")) {
            return publicIdOrUrl;
        }
        int uploadIdx = publicIdOrUrl.indexOf("/upload/");
        if (uploadIdx == -1) {
            return publicIdOrUrl;
        }
        String afterUpload = publicIdOrUrl.substring(uploadIdx + "/upload/".length());
        // Strip optional version prefix like v1234567890/
        if (afterUpload.matches("^v\\d+/.*")) {
            afterUpload = afterUpload.substring(afterUpload.indexOf('/') + 1);
        }
        int dotIdx = afterUpload.lastIndexOf('.');
        return dotIdx > 0 ? afterUpload.substring(0, dotIdx) : afterUpload;
    }
}
