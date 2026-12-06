package com.vehiclecare.service;

import com.vehiclecare.exception.BadRequestException;
import com.vehiclecare.exception.StorageException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.net.URI;
import java.util.Objects;
import java.util.UUID;
import java.util.function.Supplier;

@Service
public class R2StorageService {

    private static final long MAX_UPLOAD_BYTES = 3L * 1024 * 1024;

    private final String bucketName;
    private final String publicUrl;
    private final boolean configured;
    private final Supplier<S3Client> clientFactory;

    @Autowired
    public R2StorageService(
            @Value("${r2.account-id:}") String accountId,
            @Value("${r2.access-key-id:}") String accessKeyId,
            @Value("${r2.secret-access-key:}") String secretAccessKey,
            @Value("${r2.bucket-name:}") String bucketName,
            @Value("${r2.public-url:}") String publicUrl) {
        String normalizedAccountId = trim(accountId);
        String normalizedAccessKeyId = trim(accessKeyId);
        String normalizedSecretAccessKey = trim(secretAccessKey);
        this.bucketName = trim(bucketName);
        this.publicUrl = trimTrailingSlash(publicUrl);
        this.configured = notBlank(normalizedAccountId) && notBlank(normalizedAccessKeyId)
                && notBlank(normalizedSecretAccessKey) && notBlank(this.bucketName)
                && notBlank(this.publicUrl);
        this.clientFactory = () -> S3Client.builder()
                .endpointOverride(URI.create("https://" + normalizedAccountId + ".r2.cloudflarestorage.com"))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(normalizedAccessKeyId, normalizedSecretAccessKey)))
                .region(Region.of("auto"))
                .serviceConfiguration(S3Configuration.builder().pathStyleAccessEnabled(true).build())
                .build();
    }

    R2StorageService(String bucketName, String publicUrl, Supplier<S3Client> clientFactory) {
        this.bucketName = trim(bucketName);
        this.publicUrl = trimTrailingSlash(publicUrl);
        this.configured = notBlank(this.bucketName) && notBlank(this.publicUrl);
        this.clientFactory = Objects.requireNonNull(clientFactory);
    }

    public boolean isConfigured() {
        return configured;
    }

    public String uploadImage(MultipartFile file) {
        if (!configured) {
            throw new StorageException(
                    "Image storage is not configured. Set the required R2 environment variables.",
                    HttpStatus.SERVICE_UNAVAILABLE);
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file is required.");
        }
        if (file.getSize() > MAX_UPLOAD_BYTES) {
            throw new BadRequestException("Image is too large. Maximum size is 3 MB.");
        }

        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException e) {
            throw new BadRequestException("Image file could not be read.");
        }
        if (content.length == 0) {
            throw new BadRequestException("Image file is required.");
        }
        if (content.length > MAX_UPLOAD_BYTES) {
            throw new BadRequestException("Image is too large. Maximum size is 3 MB.");
        }

        String contentType = VehicleImageValidator.detectImageType(content);
        if (contentType == null) {
            throw new BadRequestException("Only PNG, JPEG, WebP, or GIF images are allowed.");
        }
        String objectKey = "vehicle-care/" + UUID.randomUUID() + extensionFor(contentType);

        try (S3Client s3 = clientFactory.get()) {
            PutObjectRequest request = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(objectKey)
                    .contentType(contentType)
                    .build();

            s3.putObject(request, RequestBody.fromBytes(content));
            return publicUrl + "/" + objectKey;
        } catch (SdkException e) {
            throw new StorageException("Image upload to Cloudflare R2 failed. Please try again.");
        }
    }

    private static String extensionFor(String contentType) {
        return switch (contentType) {
            case "image/png" -> ".png";
            case "image/jpeg" -> ".jpg";
            case "image/webp" -> ".webp";
            case "image/gif" -> ".gif";
            default -> "";
        };
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private static boolean notBlank(String value) {
        return value != null && !value.isBlank();
    }

    private static String trimTrailingSlash(String value) {
        String v = trim(value);
        while (v.endsWith("/")) v = v.substring(0, v.length() - 1);
        return v;
    }
}
