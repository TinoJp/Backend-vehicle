package com.vehiclecare.controller;

import com.vehiclecare.service.R2StorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.Map;

@RestController
@RequestMapping("/api")
@Tag(name = "Uploads")
public class UploadController {

    private final R2StorageService r2StorageService;

    public UploadController(R2StorageService r2StorageService) {
        this.r2StorageService = r2StorageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload an image to Cloudflare R2",
            description = "Accepts a multipart image, uploads it to the configured R2 bucket, and returns the public URL.")
    public ResponseEntity<Map<String, String>> upload(@RequestPart("file") MultipartFile file) {
        String url = r2StorageService.uploadImage(file);
        return ResponseEntity.ok(Map.of("url", url));
    }

    @PostMapping(value = "/uploads/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload an image (compat endpoint)")
    public ResponseEntity<Map<String, String>> uploadCompat(@RequestPart("file") MultipartFile file) {
        String url = r2StorageService.uploadImage(file);
        return ResponseEntity.ok(Map.of("url", url));
    }
}
