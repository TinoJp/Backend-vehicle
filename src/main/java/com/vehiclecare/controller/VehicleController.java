package com.vehiclecare.controller;

import com.vehiclecare.dto.VehicleRequest;
import com.vehiclecare.dto.VehicleResponse;
import com.vehiclecare.dto.VehicleUpdateRequest;
import com.vehiclecare.service.VehicleService;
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
@RequestMapping("/api/vehicles")
@Tag(name = "Vehicles")
public class VehicleController {

    private final VehicleService vehicleService;

    public VehicleController(VehicleService vehicleService) {
        this.vehicleService = vehicleService;
    }

    @GetMapping
    @Operation(summary = "List vehicles, optionally filtered by customer")
    public List<VehicleResponse> list(@RequestParam(required = false) UUID customerId) {
        return vehicleService.list(customerId);
    }

    @PostMapping
    @Operation(summary = "Add a vehicle",
            description = "Only registrationNumber, make, and model are required. Optional fields "
                    + "accept null and are stored as null without defaults.")
    public ResponseEntity<VehicleResponse> create(@Valid @RequestBody VehicleRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(vehicleService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a vehicle",
            description = "Omitted optional fields keep their stored value. Send null (or a blank "
                    + "string) to clear year, color, fuelType, mileage, imageUrl, or retrievalLocation.")
    public VehicleResponse update(@PathVariable UUID id,
                                  @Valid @RequestBody VehicleUpdateRequest request) {
        return vehicleService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a vehicle")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        vehicleService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
