package com.vehiclecare.controller;

import com.vehiclecare.dto.MaintenanceRecordRequest;
import com.vehiclecare.dto.MaintenanceRecordResponse;
import com.vehiclecare.dto.MaintenanceRecordUpdateRequest;
import com.vehiclecare.service.MaintenanceRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/maintenance-records")
@Tag(name = "Maintenance Records")
public class MaintenanceRecordController {

    private final MaintenanceRecordService maintenanceRecordService;

    public MaintenanceRecordController(MaintenanceRecordService maintenanceRecordService) {
        this.maintenanceRecordService = maintenanceRecordService;
    }

    @GetMapping
    @Operation(summary = "List maintenance records, optionally filtered by customer")
    public List<MaintenanceRecordResponse> list(
            @RequestParam(required = false) UUID customerId) {
        return maintenanceRecordService.list(customerId);
    }

    @PostMapping
    @Operation(summary = "Create a maintenance record (administrator only)")
    public ResponseEntity<MaintenanceRecordResponse> create(
            @Valid @RequestBody MaintenanceRecordRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(maintenanceRecordService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a maintenance record (administrator only)")
    public MaintenanceRecordResponse update(@PathVariable UUID id,
                                            @Valid @RequestBody MaintenanceRecordUpdateRequest request) {
        return maintenanceRecordService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a maintenance record (administrator only)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        maintenanceRecordService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
