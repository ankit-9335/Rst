package com.dalchini.storage.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.Uploader;
import com.dalchini.common.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CloudinaryStorageServiceTest {

    @Mock
    private Cloudinary cloudinary;

    @Mock
    private Uploader uploader;

    private CloudinaryStorageService storageService;

    @BeforeEach
    void setUp() {
        storageService = new CloudinaryStorageService(cloudinary);
    }

    @Test
    @DisplayName("uploadImage uploads valid image and returns secure_url")
    void testUploadImageSuccess() throws Exception {
        byte[] pngHeader = new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile(
                "file", "biryani.png", "image/png", pngHeader);

        when(cloudinary.uploader()).thenReturn(uploader);
        when(uploader.upload(any(byte[].class), anyMap()))
                .thenReturn(Map.of("secure_url", "https://res.cloudinary.com/demo/image/upload/v1/dalchini/foods/biryani.png"));

        String url = storageService.uploadImage(file, "foods");

        assertThat(url).isEqualTo("https://res.cloudinary.com/demo/image/upload/v1/dalchini/foods/biryani.png");
        verify(uploader).upload(any(byte[].class), anyMap());
    }

    @Test
    @DisplayName("uploadImage rejects unsupported file types")
    void testUploadImageInvalidType() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "payload.html", "text/html", "<script>alert(1)</script>".getBytes());

        assertThatThrownBy(() -> storageService.uploadImage(file, "foods"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Unsupported image type");
    }

    @Test
    @DisplayName("uploadImage rejects spoofed MIME types with invalid magic bytes")
    void testUploadImageSpoofedMimeRejected() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "fake.png", "image/png", "<script>alert(1)</script>".getBytes());

        assertThatThrownBy(() -> storageService.uploadImage(file, "foods"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Invalid image file signature");
    }

    @Test
    @DisplayName("uploadImage rejects empty files")
    void testUploadImageEmpty() {
        MockMultipartFile empty = new MockMultipartFile("file", "empty.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> storageService.uploadImage(empty, "foods"))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("cannot be empty");
    }

    @Test
    @DisplayName("deleteImage extracts public_id from full Cloudinary URL")
    void testDeleteImageExtractsPublicId() throws Exception {
        when(cloudinary.uploader()).thenReturn(uploader);

        storageService.deleteImage("https://res.cloudinary.com/demo/image/upload/v1700000000/dalchini/foods/biryani.png");

        verify(uploader).destroy(eq("dalchini/foods/biryani"), anyMap());
    }
}
