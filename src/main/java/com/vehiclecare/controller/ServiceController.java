package com.vehiclecare.controller;

import com.vehiclecare.dto.ServiceRequest;
import com.vehiclecare.dto.ServiceResponse;
import com.vehiclecare.dto.ServiceUpdateRequest;
import com.vehiclecare.service.ServiceCatalogService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/services")
@Tag(name = "Services")
public class ServiceController {

    private final ServiceCatalogService serviceCatalogService;

    public ServiceController(ServiceCatalogService serviceCatalogService) {
        this.serviceCatalogService = serviceCatalogService;
    }

    @GetMapping
    @Operation(summary = "List maintenance services")
    public List<ServiceResponse> list() {
        return serviceCatalogService.list();
    }

    @PostMapping
    @Operation(summary = "Create a maintenance service (administrator only)")
    public ResponseEntity<ServiceResponse> create(@Valid @RequestBody ServiceRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(serviceCatalogService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a maintenance service (administrator only)")
    public ServiceResponse update(@PathVariable UUID id,
                                  @Valid @RequestBody ServiceUpdateRequest request) {
        return serviceCatalogService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a maintenance service (administrator only)")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        serviceCatalogService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
