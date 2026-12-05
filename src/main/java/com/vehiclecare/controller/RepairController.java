package com.vehiclecare.controller;

import com.vehiclecare.dto.RepairCreateRequest;
import com.vehiclecare.dto.RepairResponse;
import com.vehiclecare.dto.RepairUpdateRequest;
import com.vehiclecare.service.RepairService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/api/repairs")
@Tag(name = "Repairs")
public class RepairController {

    private final RepairService repairService;

    public RepairController(RepairService repairService) {
        this.repairService = repairService;
    }

    @GetMapping
    @Operation(summary = "List repair records, optionally filtered by appointment ids")
    public List<RepairResponse> list(
            @RequestParam(required = false) List<UUID> appointmentIds) {
        return repairService.list(appointmentIds);
    }

    @PostMapping
    @Operation(summary = "Create a repair tracking record for an appointment (administrator only)")
    public ResponseEntity<RepairResponse> create(
            @Valid @RequestBody RepairCreateRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(repairService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update repair progress (administrator only)")
    public RepairResponse update(@PathVariable UUID id,
                                 @Valid @RequestBody RepairUpdateRequest request) {
        return repairService.update(id, request);
    }
}
