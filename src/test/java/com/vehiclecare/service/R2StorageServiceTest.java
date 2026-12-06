package com.vehiclecare.service;

import com.vehiclecare.exception.BadRequestException;
import com.vehiclecare.exception.StorageException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;

import java.util.Base64;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class R2StorageServiceTest {

    private static final String PUBLIC_URL = "https://pub-95947dc96fb947c49f7009ef07c24d4f.r2.dev";
    private static final byte[] PNG = Base64.getDecoder().decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk"
                    + "+A8AAQUBAScY42YAAAAASUVORK5CYII=");

    @Test
    void uploadsVerifiedImageWithGeneratedObjectKeyAndReturnsPublicUrl() {
        S3Client s3 = mock(S3Client.class);
        R2StorageService service = service(s3);
        MockMultipartFile file = new MockMultipartFile("file", "../../private.png", "image/png", PNG);

        String url = service.uploadImage(file);

        assertThat(url).startsWith(PUBLIC_URL + "/vehicle-care/");
        assertThat(url).endsWith(".png");
        String objectKey = url.substring((PUBLIC_URL + "/").length());
        assertThat(UUID.fromString(objectKey.substring("vehicle-care/".length(), objectKey.length() - 4)))
                .isNotNull();
        verify(s3).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void rejectsNonImageContentEvenWhenMimeTypeClaimsItIsPng() {
        R2StorageService service = service(mock(S3Client.class));
        MockMultipartFile file = new MockMultipartFile("file", "fake.png", "image/png", "not an image".getBytes());

        assertThatThrownBy(() -> service.uploadImage(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Only PNG, JPEG, WebP, or GIF images are allowed.");
    }

    @Test
    void rejectsFilesLargerThanThreeMegabytes() {
        R2StorageService service = service(mock(S3Client.class));
        MockMultipartFile file = new MockMultipartFile(
                "file", "large.png", "image/png", new byte[3 * 1024 * 1024 + 1]);

        assertThatThrownBy(() -> service.uploadImage(file))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Image is too large. Maximum size is 3 MB.");
    }

    @Test
    void reportsR2UploadFailuresWithoutReturningAUrl() {
        S3Client s3 = mock(S3Client.class);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().message("R2 unavailable").statusCode(503).build());
        R2StorageService service = service(s3);
        MockMultipartFile file = new MockMultipartFile("file", "valid.png", "image/png", PNG);

        assertThatThrownBy(() -> service.uploadImage(file))
                .isInstanceOf(StorageException.class)
                .hasMessage("Image upload to Cloudflare R2 failed. Please try again.");
    }

    private static R2StorageService service(S3Client s3) {
        return new R2StorageService("vehicle-images", PUBLIC_URL, () -> s3);
    }
}
